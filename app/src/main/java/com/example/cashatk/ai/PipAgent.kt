package com.example.cashatk.ai

import android.util.Base64
import com.example.cashatk.data.Budget
import com.example.cashatk.data.Goal
import com.example.cashatk.data.Transaction
import com.example.cashatk.data.parser.ImportRow
import com.example.cashatk.data.parser.normalizeDate
import com.example.cashatk.data.parser.parseAmount
import com.example.cashatk.data.parser.suggestCategory
import com.example.cashatk.data.repository.PipDataSource
import com.example.cashatk.utils.CategoryIconHelper
import com.example.cashatk.utils.formatCurrency
import com.example.cashatk.utils.money
import com.example.cashatk.utils.monthStart
import com.example.cashatk.utils.piastres
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PipAgentResult(
    val reply: String,
    val createdTransaction: Transaction? = null,
    val languageChangedTo: Boolean? = null,
    val mood: Int = 1
)

data class BankSmsAiParsed(
    val type: String,
    val amountPiastres: Long,
    val description: String,
    val categoryName: String
)

class PipAgent(private val repository: PipDataSource) {

    companion object {
        const val GEMINI_ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"
        const val GEMINI_MODEL = "gemini-3.5-flash-lite"
    }

    suspend fun handleMessage(
        userMessage: String,
        apiKey: String,
        isArabic: Boolean,
        history: List<Pair<String, String>> = emptyList()
    ): PipAgentResult {
        val trimmed = userMessage.trim()
        if (apiKey.isNotBlank()) {
            val cloudResult = runCatching { callGeminiWithTools(trimmed, apiKey, isArabic, history) }.getOrNull()
            if (cloudResult != null) return cloudResult
        }
        return handleLocally(trimmed, isArabic)
    }

    suspend fun parseReceiptImage(
        jpegBytes: ByteArray,
        apiKey: String,
        todayIso: String
    ): List<ImportRow> {
        if (apiKey.isBlank() || jpegBytes.isEmpty()) return emptyList()
        val categories = repository.getAllCategories().map { it.name }
        val base64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val prompt = """
            Extract the payment total from this receipt image (Arabic or English).
            Return ONLY valid JSON with no markdown fences:
            {"date":"$todayIso","description":"merchant or service name","amount_egp":0.0,"type":"expense"}
            Rules:
            - Look for final total ("المبلغ الكلي", "الإجمالي", "Total", "Amount Due", etc.).
            - amount_egp must be a positive number (e.g. 4368.86). If unreadable return 0.
            - Keep description concise (merchant/university/store name, max 60 chars).
            - Available categories for context: ${categories.joinToString(", ")}.
        """.trimIndent()

        val userContent = JSONArray()
            .put(JSONObject().put("type", "text").put("text", prompt))
            .put(
                JSONObject()
                    .put("type", "image_url")
                    .put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$base64"))
            )

        val body = JSONObject()
            .put("model", GEMINI_MODEL)
            .put("max_tokens", 300)
            .put(
                "messages",
                JSONArray()
                    .put(JSONObject().put("role", "user").put("content", userContent))
            )

        val responseJson = postJson(apiKey, body)
        val raw = responseJson.getJSONArray("choices").getJSONObject(0)
            .getJSONObject("message").optString("content").trim()
        val jsonStr = extractJsonObject(raw) ?: return emptyList()
        val obj = JSONObject(jsonStr)
        val amountEgp = obj.optDouble("amount_egp", 0.0)
        if (amountEgp <= 0.0) return emptyList()
        val piastres = (amountEgp * 100.0).toLong()
        val desc = obj.optString("description", "Receipt").trim().ifBlank { "Receipt" }.take(100)
        val dateRaw = obj.optString("date", todayIso)
        val day = normalizeDate(dateRaw) ?: todayIso
        val type = if (obj.optString("type").equals("income", true)) "income" else "expense"
        return listOf(ImportRow(date = day, description = desc, amount = piastres, type = type))
    }

    suspend fun parseBankSmsWithAi(
        sender: String,
        bodyText: String,
        apiKey: String
    ): BankSmsAiParsed? {
        if (apiKey.isBlank()) return null
        val categories = repository.getAllCategories().map { it.name }
        val prompt = """
            Analyze this bank SMS from "$sender":
            "$bodyText"
            If this is a real completed EGP payment, transfer, withdrawal, purchase, deposit, or salary, return ONLY valid JSON:
            {"valid":true,"type":"expense","amount_egp":10.0,"description":"short merchant or transfer label","category":"one of: ${categories.joinToString(", ")}"}
            If this is an OTP, verification code, failed/declined transaction, or promotional SMS, return:
            {"valid":false}
            Note: In Arabic Egyptian bank SMS, "تحويل لحظي من" / "خصم" / "شراء" / "سحب" = expense; "إيداع" / "استلام" / "تحويل لحظي إلى حسابكم" = income; "جم" = EGP.
        """.trimIndent()
        val body = JSONObject()
            .put("model", GEMINI_MODEL)
            .put("max_tokens", 200)
            .put(
                "messages",
                JSONArray().put(JSONObject().put("role", "user").put("content", prompt))
            )
        val responseJson = postJson(apiKey, body)
        val raw = responseJson.getJSONArray("choices").getJSONObject(0)
            .getJSONObject("message").optString("content").trim()
        val jsonStr = extractJsonObject(raw) ?: return null
        val obj = JSONObject(jsonStr)
        if (!obj.optBoolean("valid", false)) return null
        val amountEgp = obj.optDouble("amount_egp", 0.0)
        if (amountEgp <= 0.0) return null
        val type = if (obj.optString("type").equals("income", true)) "income" else "expense"
        val desc = obj.optString("description", sender).trim().ifBlank { sender }
        val cat = obj.optString("category", "General / Other")
        return BankSmsAiParsed(
            type = type,
            amountPiastres = (amountEgp * 100.0).toLong(),
            description = "$desc · Bank SMS",
            categoryName = cat
        )
    }

    private suspend fun callGeminiWithTools(
        userMessage: String,
        apiKey: String,
        isArabic: Boolean,
        history: List<Pair<String, String>>
    ): PipAgentResult {
        val summaryJson = buildContextSummary()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val appLang = if (isArabic) "Arabic" else "English"
        val systemPrompt = """
            You are Pip, Cashatk's warm, intelligent personal finance assistant in Egypt (currency: EGP / ج.م).
            Today is $today. App UI language is $appLang.
            User's live monthly financial snapshot & categories: $summaryJson

            Rules:
            1. Always reply naturally in the SAME language the user just wrote in (Egyptian Arabic if Arabic, English if English). Never mix languages in one greeting or sentence unless quoting a name.
            2. Be genuinely conversational, empathetic, and helpful! Answer greetings like "how are you" warmly, comfort the user when they complain about spending a lot, give practical trip planning advice or ask clarifying questions when they want to plan a trip, and give insightful commentary with numbers when they ask for a month summary.
            3. Use conversation history to understand follow-ups (e.g. if user previously logged an expense and now says "200 in mall", understand they spent 200 EGP at the mall and call add_transaction with category Shopping!).
            4. Always pick the MOST accurate category from the user's categories list (e.g. Starbucks/coffee/fruits/restaurant -> Food & Dining; mall/clothes/Carrefour -> Shopping; Uber/fuel -> Transportation; university/courses -> Education; pharmacy/doctor -> Health & Medical). Never default to General / Other when a clear category fits.
            5. Call the provided tools whenever the user wants to record an expense/income, set a budget, create a savings goal, switch app language, or inspect their monthly summary.
            6. Never output robotic "Try asking me:" lists. Keep replies concise, friendly, and human.
        """.trimIndent()

        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt))

        history.takeLast(24).forEach { (role, content) ->
            messages.put(JSONObject().put("role", role).put("content", content))
        }
        messages.put(JSONObject().put("role", "user").put("content", userMessage))

        val body = JSONObject()
            .put("model", GEMINI_MODEL)
            .put("max_tokens", 500)
            .put("tools", buildToolDefinitions())
            .put("tool_choice", "auto")
            .put("messages", messages)

        val responseJson = postJson(apiKey, body)
        val messageObj = responseJson.getJSONArray("choices").getJSONObject(0).getJSONObject("message")
        val toolCalls = messageObj.optJSONArray("tool_calls")
        if (toolCalls != null && toolCalls.length() > 0) {
            val firstCall = toolCalls.getJSONObject(0)
            val fn = firstCall.getJSONObject("function")
            val fnName = fn.getString("name")
            val args = runCatching { JSONObject(fn.optString("arguments", "{}")) }.getOrDefault(JSONObject())
            val userWroteArabic = containsArabic(userMessage)
            return executeTool(fnName, args, if (userWroteArabic) true else isArabic)
        }

        val content = messageObj.optString("content").trim()
        require(content.isNotEmpty())
        val lowerMsg = userMessage.lowercase(Locale.ROOT)
        val mood = when {
            Regex("spent.*lot|too much|broke|فلوس كتير|صرفت كتير|مفلس").containsMatchIn(lowerMsg) -> 3
            Regex("trip|travel|salary|bonus|سفر|رحلة|مرتب").containsMatchIn(lowerMsg) -> 0
            else -> 1
        }
        return PipAgentResult(reply = content, mood = mood)
    }

    private suspend fun postJson(apiKey: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val conn = (URL(GEMINI_ENDPOINT).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
            setRequestProperty("Content-Type", "application/json")
        }
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) {
                val err = runCatching { conn.errorStream?.bufferedReader()?.readText().orEmpty() }.getOrDefault("")
                error("HTTP ${conn.responseCode}: $err")
            }
            JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }

    private fun extractJsonObject(raw: String): String? {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return raw.substring(start, end + 1)
    }

    private fun containsArabic(text: String): Boolean =
        text.any { it in '\u0600'..'\u06FF' }

    private suspend fun addTransactionDirect(
        type: String,
        amountEgp: Double,
        description: String,
        categoryHint: String,
        isArabic: Boolean
    ): PipAgentResult {
        if (amountEgp <= 0.0) {
            return PipAgentResult(
                reply = if (isArabic) "محتاج مبلغ صحيح عشان أسجل المعاملة." else "Please specify a valid amount.",
                mood = 2
            )
        }
        val categories = repository.getAllCategories()
        val exactMatch = categories.firstOrNull {
            it.name.equals(categoryHint, true) ||
                CategoryIconHelper.localizedCategoryName(it.name, true).equals(categoryHint, true)
        }
        val matchedName = exactMatch?.name ?: suggestCategory("$categoryHint $description", categories.map { it.name })
        val cat = exactMatch ?: categories.firstOrNull { it.name.equals(matchedName, true) }
            ?: categories.firstOrNull()
        val tx = Transaction(
            categoryId = cat?.id ?: 1,
            amount = amountEgp,
            date = System.currentTimeMillis(),
            description = description.ifBlank { null },
            type = type
        )
        val id = repository.insertTransaction(tx).toInt()
        val saved = tx.copy(id = id)
        val catLabel = CategoryIconHelper.localizedCategoryName(cat?.name, isArabic)
        val formattedAmt = formatCurrency(saved.piastres, isArabic, if (type == "income") "+" else "-")
        val msg = if (type == "income") {
            if (isArabic) "عاش! تم تسجيل دخل $formattedAmt ($catLabel)"
            else "Awesome! Income added: $formattedAmt ($catLabel)"
        } else if (saved.piastres >= 100_000L) {
            if (isArabic) "معلش تتعوض! تم تسجيل مصروف $formattedAmt ($catLabel)"
            else "Big spend — you've got this! Expense added: $formattedAmt ($catLabel)"
        } else {
            if (isArabic) "تم تسجيل مصروف $formattedAmt ($catLabel)"
            else "Expense added: $formattedAmt ($catLabel)"
        }
        return PipAgentResult(
            reply = msg,
            createdTransaction = saved,
            mood = if (type == "income") 0 else if (saved.piastres >= 100_000L) 3 else 1
        )
    }

    private suspend fun executeTool(
        name: String,
        args: JSONObject,
        isArabic: Boolean
    ): PipAgentResult {
        return when (name) {
            "add_transaction" -> {
                val type = if (args.optString("type", "expense").equals("income", true)) "income" else "expense"
                val amountEgp = args.optDouble("amount_egp", 0.0)
                val description = args.optString("description", "").trim()
                val categoryHint = args.optString("category_name", description)
                addTransactionDirect(type, amountEgp, description, categoryHint, isArabic)
            }

            "add_budget" -> {
                val limitEgp = args.optDouble("limit_egp", 0.0)
                val catHint = args.optString("category_name", "General / Other")
                val categories = repository.getAllCategories()
                val matchedName = suggestCategory(catHint, categories.map { it.name })
                val cat = categories.firstOrNull { it.name.equals(matchedName, true) } ?: categories.firstOrNull()
                val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
                val limitPiastres = (limitEgp * 100).toLong()
                if (cat != null && limitPiastres > 0L) {
                    val existing = repository.getBudgetsForMonth(monthKey).firstOrNull { it.categoryId == cat.id }
                    if (existing == null) {
                        repository.insertBudget(Budget(categoryId = cat.id, month = monthKey, limitPiastres = limitPiastres))
                    } else {
                        repository.updateBudget(existing.copy(limitPiastres = limitPiastres))
                    }
                    val catLabel = CategoryIconHelper.localizedCategoryName(cat.name, isArabic)
                    PipAgentResult(
                        reply = if (isArabic) "تم ضبط ميزانية $catLabel بمبلغ ${formatCurrency(limitPiastres, true)} لهذا الشهر."
                        else "Budget set for $catLabel: ${formatCurrency(limitPiastres, false)} for $monthKey.",
                        mood = 0
                    )
                } else {
                    PipAgentResult(
                        reply = if (isArabic) "لم أتمكن من ضبط الميزانية، تأكد من المبلغ والفئة." else "Please provide a valid budget amount and category.",
                        mood = 2
                    )
                }
            }

            "add_savings_goal" -> {
                val goalName = args.optString("name", "").trim()
                val targetEgp = args.optDouble("target_egp", 0.0)
                val targetPiastres = (targetEgp * 100).toLong()
                if (goalName.isNotEmpty() && targetPiastres > 0L) {
                    repository.insertGoal(Goal(name = goalName, targetPiastres = targetPiastres))
                    PipAgentResult(
                        reply = if (isArabic) "يلا بينا! تم إنشاء هدف ادخار \"$goalName\" بمبلغ ${formatCurrency(targetPiastres, true)}."
                        else "Awesome! Savings goal \"$goalName\" created with target ${formatCurrency(targetPiastres, false)}.",
                        mood = 0
                    )
                } else {
                    PipAgentResult(
                        reply = if (isArabic) "قولي اسم الهدف والمبلغ المستهدف عشان أعملهولك." else "Tell me the goal name and target amount in EGP and I'll set it up!",
                        mood = 1
                    )
                }
            }

            "set_language" -> {
                val lang = args.optString("language", "en").lowercase(Locale.ROOT)
                val targetAr = lang == "ar" || lang.contains("arab")
                repository.setArabic(targetAr)
                PipAgentResult(
                    reply = if (targetAr) "تم التحويل للغة العربية." else "Switched language to English.",
                    languageChangedTo = targetAr,
                    mood = 0
                )
            }

            "get_month_summary" -> {
                PipAgentResult(reply = buildReadableSummary(isArabic), mood = 1)
            }

            else -> handleLocally("", isArabic)
        }
    }

    private suspend fun handleLocally(message: String, isArabic: Boolean): PipAgentResult {
        val replyAr = containsArabic(message) || isArabic
        val lower = message.lowercase(Locale.ROOT)
        val normalized = lower.replace('٫', '.').map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")

        if (Regex("switch.*arabic|change.*arabic|حول للعربي|حول عربي|لغة عربية|اللغة العربية").containsMatchIn(lower)) {
            repository.setArabic(true)
            return PipAgentResult(reply = "تم التحويل للغة العربية.", languageChangedTo = true, mood = 0)
        }
        if (Regex("switch.*english|change.*english|حول للانجليزي|حول للإنجليزي|لغة انجليزية|اللغة الإنجليزية").containsMatchIn(lower)) {
            repository.setArabic(false)
            return PipAgentResult(reply = "Switched language to English.", languageChangedTo = false, mood = 0)
        }

        if (Regex("how are you|hello|\\bhi\\b|hey|ازيك|إزيك|عامل ايه|عامل إيه|اهلا|أهلا|السلام عليكم").containsMatchIn(lower)) {
            return PipAgentResult(
                reply = if (replyAr) "الحمد لله تمام! أنا بيب، مساعدك الشخصي لمصاريفك. تحب نتابع إيه النهارده؟"
                else "I'm doing great, thanks for asking! I'm Pip, your finance buddy. How can I help you today?",
                mood = 0
            )
        }

        if (Regex("spent.*lot|too much|broke|فلوس كتير|صرفت كتير|دفعت فلوس كتير|مفلس").containsMatchIn(lower)) {
            return PipAgentResult(
                reply = if (replyAr) "معلش تتعوض يا بطل! المهم إننا متابعين كل حاجة. تحب نراجع مصاريف الشهر سوا أو نحط ميزانية للفترة الجاية؟"
                else "Don't stress — we've all been there! Want to review this month's spending together or set a quick budget?",
                mood = 3
            )
        }

        val isGoalIntent = Regex("goal|trip|travel|سفر|سفرية|هدف|ادخار|دهب").containsMatchIn(normalized)
        val amountMatch = Regex("""[0-9][0-9,.٬]*""").find(normalized)
        val parsedPiastres = amountMatch?.value?.let { parseAmount(it.trimEnd('.', ',')) }

        if (isGoalIntent && parsedPiastres != null && parsedPiastres > 0L) {
            val goalTitle = message.take(40)
            repository.insertGoal(Goal(name = goalTitle, targetPiastres = parsedPiastres))
            return PipAgentResult(
                reply = if (replyAr) "يلا بينا! تم إنشاء هدف \"$goalTitle\" بمبلغ ${formatCurrency(parsedPiastres, true)}."
                else "Awesome! Created savings goal \"$goalTitle\" (${formatCurrency(parsedPiastres, false)}).",
                mood = 0
            )
        }
        if (isGoalIntent) {
            return PipAgentResult(
                reply = if (replyAr) "فكرة حلوة جداً! رايح فين والميزانية المتوقعة كام عشان أعملك هدف ادخار ونظبطها سوا؟"
                else "Sounds exciting! Where are you planning to go and what's your target budget so I can set up a savings goal for you?",
                mood = 0
            )
        }

        val isIncomeIntent = Regex("""(received|earned|got paid|add income|salary|استلمت|قبضت|أضف دخل|مرتب|دخل)""").containsMatchIn(normalized)
        val isExpenseIntent = Regex("""(spent|paid|bought|add expense|in |at |دفعت|صرفت|اشتريت|أضف مصروف|في )""").containsMatchIn(normalized)
        if ((isIncomeIntent || isExpenseIntent) && parsedPiastres != null && parsedPiastres > 0L) {
            val type = if (isIncomeIntent) "income" else "expense"
            return addTransactionDirect(
                type = type,
                amountEgp = parsedPiastres / 100.0,
                description = message.take(60),
                categoryHint = if (isIncomeIntent) "salary" else message,
                isArabic = replyAr
            )
        }

        if (Regex("summary|month|ملخص|الشهر|رصيد|صرف").containsMatchIn(lower)) {
            return PipAgentResult(reply = buildReadableSummary(replyAr), mood = 1)
        }

        return PipAgentResult(
            reply = if (replyAr) {
                "معاك يا سيدي! قولي لو عايز تسجل مصروف أو دخل، أو تخطط لهدف ادخار، أو تسألني عن مصاريفك."
            } else {
                "I'm right here with you! Tell me what you spent, earned, or want to plan and I'll handle it."
            },
            mood = 1
        )
    }

    private suspend fun buildReadableSummary(isArabic: Boolean): String {
        val start = monthStart(System.currentTimeMillis()).timeInMillis
        val end = monthStart(start, 1).timeInMillis
        val txns = repository.getTransactionsInRange(start, end)
        val income = txns.filter { it.type == "income" }.sumOf { it.piastres }
        val expense = txns.filter { it.type == "expense" }.sumOf { it.piastres }
        val net = income - expense
        val tip = when {
            expense == 0L && income == 0L -> if (isArabic) "لسه مفيش معاملات مسجلة الشهر ده." else "No transactions recorded yet this month."
            net >= 0L -> if (isArabic) "وضعك المالي ممتاز وماشي في الأمان الشهر ده!" else "You're in the green and managing your cash flow well this month!"
            else -> if (isArabic) "مصروفاتك أعلى من دخلك الشهر ده، خلينا نراقب المصاريف شوية." else "Expenses are higher than income this month — let's keep a close eye on spending."
        }
        return if (isArabic) {
            "ملخص الشهر:\n• الدخل: ${formatCurrency(income, true, "+")}\n• المصروفات: ${formatCurrency(expense, true, "-")}\n• الصافي: ${formatCurrency(kotlin.math.abs(net), true, if (net >= 0) "+" else "-")}\n$tip"
        } else {
            "This month's summary:\n• Income: ${formatCurrency(income, false, "+")}\n• Expenses: ${formatCurrency(expense, false, "-")}\n• Net: ${formatCurrency(kotlin.math.abs(net), false, if (net >= 0) "+" else "-")}\n$tip"
        }
    }

    private suspend fun buildContextSummary(): JSONObject {
        val start = monthStart(System.currentTimeMillis()).timeInMillis
        val end = monthStart(start, 1).timeInMillis
        val txns = repository.getTransactionsInRange(start, end)
        val categories = repository.getAllCategories()
        val income = txns.filter { it.type == "income" }.sumOf { it.piastres }
        val expense = txns.filter { it.type == "expense" }.sumOf { it.piastres }
        return JSONObject()
            .put("currency", "EGP")
            .put("income", income / 100.0)
            .put("expenses", expense / 100.0)
            .put("net", (income - expense) / 100.0)
            .put("categories", JSONArray(categories.map { it.name }))
    }

    private fun buildToolDefinitions(): JSONArray {
        return JSONArray()
            .put(
                toolSpec(
                    name = "add_transaction",
                    description = "Add an expense or income transaction in EGP to Cashatk. Infer the best matching category_name from the user's categories.",
                    properties = JSONObject()
                        .put("type", JSONObject().put("type", "string").put("enum", JSONArray().put("expense").put("income")))
                        .put("amount_egp", JSONObject().put("type", "number"))
                        .put("description", JSONObject().put("type", "string"))
                        .put("category_name", JSONObject().put("type", "string")),
                    required = listOf("type", "amount_egp", "category_name")
                )
            )
            .put(
                toolSpec(
                    name = "add_budget",
                    description = "Create or update a monthly category budget in EGP",
                    properties = JSONObject()
                        .put("category_name", JSONObject().put("type", "string"))
                        .put("limit_egp", JSONObject().put("type", "number")),
                    required = listOf("category_name", "limit_egp")
                )
            )
            .put(
                toolSpec(
                    name = "add_savings_goal",
                    description = "Create a new savings goal such as a travel plan or purchase",
                    properties = JSONObject()
                        .put("name", JSONObject().put("type", "string"))
                        .put("target_egp", JSONObject().put("type", "number")),
                    required = listOf("name", "target_egp")
                )
            )
            .put(
                toolSpec(
                    name = "set_language",
                    description = "Switch app language between Arabic (ar) and English (en)",
                    properties = JSONObject()
                        .put("language", JSONObject().put("type", "string").put("enum", JSONArray().put("ar").put("en"))),
                    required = listOf("language")
                )
            )
            .put(
                toolSpec(
                    name = "get_month_summary",
                    description = "Get current month income, expenses, and net cash flow",
                    properties = JSONObject(),
                    required = emptyList()
                )
            )
    }

    private fun toolSpec(
        name: String,
        description: String,
        properties: JSONObject,
        required: List<String>
    ): JSONObject {
        val params = JSONObject()
            .put("type", "object")
            .put("properties", properties)
            .put("required", JSONArray(required))
        return JSONObject()
            .put("type", "function")
            .put(
                "function",
                JSONObject()
                    .put("name", name)
                    .put("description", description)
                    .put("parameters", params)
            )
    }
}

package com.example.cashatk

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.flow.collectLatest
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.cashatk.data.*
import java.text.SimpleDateFormat
import java.util.*

class HomeActivity : AppCompatActivity() {
    private var refresh by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RecurringEngine.start(this)
        setContent { Cashatk(refresh) { refresh++ } }
    }

    override fun onResume() {
        super.onResume()
        println("resume refresh=$refresh")
        refresh++
    }
}

@Composable
fun Pip(mood: Int, size: Int) {
    val context = LocalContext.current
    val sprite = remember { BitmapFactory.decodeResource(context.resources, R.drawable.pip).asImageBitmap() }
    val w = sprite.width / 2
    val h = sprite.height / 2
    Canvas(Modifier.size(size.dp)) {
        drawImage(sprite, IntOffset(mood % 2 * w, mood / 2 * h), IntSize(w, h),
            dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()))
    }
}

private fun palette(ink: Long, accent: Long, paper: Long, soft: Long) = lightColorScheme(
    primary = Color(accent), onPrimary = Color.White, secondary = Color(ink),
    background = Color(paper), surface = Color(paper), surfaceContainer = Color(paper),
    onSurface = Color(ink), onBackground = Color(ink), onSurfaceVariant = Color(ink).copy(alpha = .74f),
    primaryContainer = Color(soft), onPrimaryContainer = Color(accent),
    secondaryContainer = Color(soft), onSecondaryContainer = Color(accent),
    surfaceVariant = Color(soft), outlineVariant = Color(ink).copy(alpha = .14f)
)
val themes = linkedMapOf(
    "Folio" to palette(0xff242820, 0xffa83518, 0xfffaf9f4, 0xfff7dfcf),
    "Blueprint" to palette(0xff17243c, 0xff2243ad, 0xfff7f9ff, 0xffdbe5fd),
    "Botanical" to palette(0xff253325, 0xff39603a, 0xfff8f9ef, 0xffe0ecd2)
)

@Composable
private fun Cashatk(refresh: Int, reload: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("appearance", 0) }
    var theme by remember { mutableStateOf(prefs.getString("theme", "Folio")!!) }
    var ar by remember { mutableStateOf(prefs.getBoolean("ar", false)) }
    val name = remember(refresh) { PreferenceHelper(context).getUserName().ifBlank { "Cashatk" } }
    val avatar by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, refresh) {
        value = withContext(Dispatchers.IO) {
            val file = context.filesDir.resolve("profile-photo.jpg")
            if (file.exists()) BitmapFactory.decodeFile(file.path)?.asImageBitmap() else null
        }
    }
    var page by rememberSaveable { mutableIntStateOf(0) }
    var start by rememberSaveable { mutableLongStateOf(monthStart(prefs.getLong("month", System.currentTimeMillis())).timeInMillis) }
    var settings by remember { mutableStateOf(false) }
    var chat by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Any?>(null) }
    var importing by rememberSaveable { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var loadFailed by remember { mutableStateOf(false) }
    val book by produceState<Book?>(null, start, refresh) {
        loadFailed = false
        val month = start
        try {
            val db = AppDatabase.getInstance(context)
            RecurringEngine.recordDue(db)
            db.invalidationTracker.createFlow("transactions", "recurring_schedules").collectLatest {
                value = loadBook(context, month)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            loadFailed = true
        }
    }
    val titles = if (ar) listOf("الرئيسية","المعاملات","التحليل","التخطيط","حسابي")
        else listOf("Home","Transactions","Analytics","Planning","Profile")
    val colors = themes.getValue(theme)
    fun select(time: Long) {
        start = time
        prefs.edit().putLong("month", start).apply()
    }
    BackHandler(page != 0) { page = 0 }
    CompositionLocalProvider(LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        MaterialTheme(colorScheme = colors) {
            Scaffold(floatingActionButtonPosition = if (ar) FabPosition.Start else FabPosition.End,
                floatingActionButton = {
                    AnimatedVisibility(page != 4 && book != null && !loadFailed,
                        enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                        val angle by animateFloatAsState(if (adding) 45f else 0f, label = "Add menu")
                        FloatingActionButton({ adding = true }, shape = CircleShape, containerColor = colors.primary) {
                            Icon(Icons.Default.Add, if (ar) "إضافة" else "Add transaction", Modifier.rotate(angle).size(28.dp))
                        }
                    }
                }, bottomBar = {
                    CashNavigation(titles, page) { page = it }
            }) { padding ->
                Column(Modifier.padding(padding).padding(horizontal = 16.dp)) {
                    Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Cashatk.", Modifier.weight(1f), fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold, fontSize = 25.sp, letterSpacing = (-1).sp)
                        IconButton({ settings = true }) { Icon(Icons.Default.Settings, "Theme") }
                        TextButton({
                            ar = !ar
                            prefs.edit().putBoolean("ar", ar).apply()
                        }) { Text(if (ar) "English" else "العربية") }
                        Surface(onClick = { context.startActivity(Intent(context, ProfileActivity::class.java)) },
                            shape = CircleShape, color = colors.onSurface, contentColor = colors.surface) {
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                val photo = avatar
                                if (photo != null) Image(photo, if (ar) "حسابي" else "Profile", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                else Text(name.split(" ").take(2).joinToString("") { it.take(1) }.uppercase(), fontSize = 13.sp)
                            }
                        }
                    }
                    HorizontalDivider()
                    val data = book
                    if (loadFailed) {
                        Text(if (ar) "تعذر تحميل البيانات" else "Couldn’t load your transactions.")
                        Button(onClick = reload) { Text(if (ar) "إعادة المحاولة" else "Retry") }
                        return@Column
                    }
                    if (data == null || data.start != start) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        return@Column
                    }
                    val tabs = rememberSaveableStateHolder()
                    AnimatedContent(page, transitionSpec = {
                        val sign = if ((targetState > initialState) != ar) 1 else -1
                        (fadeIn(tween(190)) + slideInHorizontally(tween(230)) { sign * it / 10 })
                            .togetherWith(fadeOut(tween(100)) + slideOutHorizontally(tween(160)) { -sign * it / 12 })
                            .using(null)
                    }, label = "Finance tabs") { tab ->
                        tabs.SaveableStateProvider(tab) {
                            FinancePage(data, tab, titles[tab], name, ar, ::select, { chat = true }, { editing = it })
                        }
                    }
                    if (adding) AddMenu(data,ar,{adding=false},{adding=false; importing=true}) {
                        adding=false
                        editing=it
                    }
                    if (chat) AskPip(data, ar, reload, { chat = false; importing = true }) { chat = false }
                    if (importing) ImportDialog(data, ar, { importing=false }, { importing=false; reload() })
                    editing?.let { Editor(data, it, ar, { editing = null }, { editing = null; reload() }, { editing=null; importing=true }) }
                }
            }
            if (settings) AlertDialog(onDismissRequest = { settings = false },
                title = { Text(if (ar) "المظهر" else "Appearance") },
                text = { Column {
                    themes.forEach { (label, scheme) ->
                        Row(Modifier.fillMaxWidth().clickable {
                            theme = label
                            prefs.edit().putString("theme", label).apply()
                            settings = false
                        }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(22.dp).background(scheme.primary, CircleShape))
                            Text(label, Modifier.padding(horizontal = 14.dp).weight(1f))
                            if (theme == label) Icon(Icons.Default.Check, null)
                        }
                    }
                } }, confirmButton = { TextButton({ settings = false }) { Text(if (ar) "تم" else "Done") } })
        }
    }
}


@Composable
private fun FinancePage(
    data: Book, page: Int, title: String, name: String, ar: Boolean,
    select: (Long) -> Unit, ask: () -> Unit, edit: (Any) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val start = data.start
    val locale = if (ar) Locale.forLanguageTag("ar") else Locale.ENGLISH
    key(page) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 16.dp,bottom = 94.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (page == 0 && !ar) "Dashboard" else title,
                        fontSize = 29.sp, fontFamily = FontFamily.Serif)
                    Text(if (page != 0) "EGP" else (if (ar) "مرحبًا، " else "Welcome back, ") + name.substringBefore(" "),
                        color = colors.onSurfaceVariant, fontSize = 13.sp)
                }
                FilledTonalButton({ ask() }) {
                    Pip(1, 25)
                    Text(if (ar) " اسأل بيب" else " Ask Pip")
                }
            }
            if(page == 4) { ProfilePanel(ar); return@Column }
            if(page == 2) { Analytics(data, ar); return@Column }
            Row(Modifier.fillMaxWidth().background(colors.outlineVariant.copy(alpha=.06f), RoundedCornerShape(14.dp)),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton({ select(monthStart(start,-1).timeInMillis) }) { Text(if (ar) "›" else "‹", fontSize = 23.sp) }
                TextButton({
                    val c = monthStart(start)
                    DatePickerDialog(context, { _, year, month, _ ->
                        c.set(year, month, 1)
                        select(c.timeInMillis)
                    }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), 1).show()
                }) { Text(SimpleDateFormat("MMMM yyyy", locale).format(Date(start)), color = colors.onSurface) }
                TextButton({ select(monthStart(start,1).timeInMillis) }) { Text(if (ar) "‹" else "›", fontSize = 23.sp) }
            }
            val now = System.currentTimeMillis()
            val date = if (monthStart(now).timeInMillis == start) now else start
            when (page) {
                0 -> {
                    Overview(data, ar, false)
                    Ledger(data,0,ar,date,edit)
                }
                1,3 -> {
                    val planning=page==3
                    val tabs = if (planning) {
                        if(ar) listOf("ميزانيات","أهداف","متكرر") else listOf("Budgets","Goals","Recurring")
                    } else if(ar) listOf("مصروفات","الدخل") else listOf("Expenses","Income")
                    var tab by rememberSaveable(page) { mutableIntStateOf(0) }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        tabs.forEachIndexed { index, label ->
                            FilterChip(tab==index,{tab=index},{Text(label)})
                        }
                    }
                    if(planning && tab==2) {
                        if(data.schedules.isEmpty()) Text(if(ar) "لا توجد مواعيد" else "Choose a repeat interval when adding an expense or income.")
                        data.schedules.forEach { rule ->
                            Surface(onClick={edit(rule)},shape=RoundedCornerShape(14.dp),tonalElevation=3.dp) {
                                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                    Text(rule.name.ifBlank { data.category(rule.categoryId) },fontWeight=FontWeight.Bold)
                                    FitAmount("EGP "+money(rule.amountPiastres))
                                    val status=if(rule.active) rule.nextDay else if(ar) "متوقف" else "Paused"
                                    Text("×"+rule.every+" "+rule.interval+" · "+status)
                                }
                            }
                        }
                    } else key(tab) { Ledger(data,if(planning) tab+3 else tab+1,ar,date,edit) }
                }
            }
        }
    }
}

@Composable
fun FitAmount(text:String, modifier:Modifier=Modifier, size:Int=22,
              color:Color=MaterialTheme.colorScheme.onSurface) {
    BasicText(text,modifier,style=TextStyle(color=color,fontWeight=FontWeight.Bold),
        maxLines=1,autoSize=TextAutoSize.StepBased(minFontSize=8.sp,maxFontSize=size.sp,stepSize=1.sp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMenu(book:Book,ar:Boolean,close:()->Unit,importFile:()->Unit,edit:(Any)->Unit) {
    val now=System.currentTimeMillis()
    val date=if(monthStart(now).timeInMillis==book.start) now else book.start
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = close, containerColor = colors.surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (ar) "إضافة" else "Add to Cashatk", fontFamily = FontFamily.Serif,
                fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("expense", "income").forEach { type ->
                    val expense = type == "expense"
                    val label = if (expense) { if (ar) "مصروف" else "Expense" } else if (ar) "دخل" else "Income"
                    Surface(
                        onClick = { edit(Transaction(categoryId = 0, amount = 0.0, date = date, type = type)) },
                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(22.dp),
                        color = if (expense) colors.primary else colors.primaryContainer,
                        contentColor = if (expense) colors.onPrimary else colors.onPrimaryContainer
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Icon(if (expense) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                null, Modifier.size(28.dp))
                            Text(label, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    }
                }
            }
            Surface(onClick = importFile, shape = RoundedCornerShape(20.dp),
                color = colors.onSurface.copy(alpha = .05f)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pip(1, 44)
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        Text(if (ar) "مسح إيصال أو استيراد ملف" else "Scan receipt or import", fontWeight = FontWeight.Bold)
                        Text(if (ar) "كاميرا · صورة · PDF · CSV · XLSX" else "Camera · Photo · PDF · CSV · XLSX",
                            color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton({ edit(Budget(categoryId = 0, month = book.month, limitPiastres = 0)) },
                    Modifier.weight(1f)) { Text(if (ar) "ميزانية" else "Budget") }
                OutlinedButton({ edit(Goal(name = "", targetPiastres = 0)) },
                    Modifier.weight(1f)) { Text(if (ar) "هدف" else "Savings goal") }
            }
        }
    }
}

@Composable
private fun ProfilePanel(ar:Boolean) {
    val context=LocalContext.current
    fun open(screen:Class<*>) = context.startActivity(Intent(context,screen))
    OutlinedButton({ open(ProfileActivity::class.java) },Modifier.fillMaxWidth()) {
        Text(if(ar) "الملف والأمان" else "Profile & security")
    }
    OutlinedButton({ open(CategoriesActivity::class.java) },Modifier.fillMaxWidth()) {
        Text(if(ar) "الفئات" else "Manage categories")
    }
    HorizontalDivider()
    BankSettings(ar)
}

@Composable
private fun CashNavigation(titles: List<String>, page: Int, select: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val icons = listOf(Icons.Default.Home, Icons.AutoMirrored.Filled.List, Icons.Default.DateRange,
        Icons.Default.Star, Icons.Default.Person)
    Surface(shadowElevation = 6.dp, shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Row(Modifier.navigationBarsPadding().fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
            titles.forEachIndexed { index, label ->
                val selected = index == page
                val tint by animateColorAsState(if (selected) colors.primary else colors.onSurfaceVariant, label = "Tab tint")
                val progress by animateFloatAsState(if (selected) 1f else 0f, tween(200), label = "Tab selection")
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                        .selectable(selected, role = Role.Tab) { select(index) }.padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.size(52.dp, 32.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(progress)
                            .background(colors.primaryContainer.copy(alpha = progress), CircleShape))
                        if (index == 2) {
                            Row(Modifier.height(20.dp), verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                listOf(9, 18, 13).forEach { height ->
                                    Box(Modifier.size(4.dp, (height + progress * 2).dp).background(tint, CircleShape))
                                }
                            }
                        } else Icon(icons[index], null, Modifier.scale(.9f + progress * .1f), tint = tint)
                    }
                    Spacer(Modifier.height(3.dp))
                    BasicText(label, style = TextStyle(color = tint, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                        maxLines = 1, autoSize = TextAutoSize.StepBased(8.sp, 11.sp, 1.sp))
                }
            }
        }
    }
}

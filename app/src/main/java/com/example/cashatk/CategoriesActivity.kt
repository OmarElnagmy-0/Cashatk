package com.example.cashatk

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.room.withTransaction
import com.example.cashatk.data.*
import com.example.cashatk.utils.CategoryIconHelper
import kotlinx.coroutines.launch

private val symbols = mapOf("Home" to Icons.Default.Home, "Star" to Icons.Default.Star,
    "Favorite" to Icons.Default.Favorite, "Person" to Icons.Default.Person,
    "Work" to Icons.Default.Build, "Cart" to Icons.Default.ShoppingCart,
    "Phone" to Icons.Default.Phone, "Location" to Icons.Default.LocationOn)
private val hues = listOf(0xffa83518,0xff276859,0xff375cb3,0xff805399,0xffac6c18,0xff414338)

class CategoriesActivity : AppCompatActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val prefs = getSharedPreferences("appearance",0)
        setContent {
            val ar = prefs.getBoolean("ar",false)
            CompositionLocalProvider(LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            MaterialTheme(colorScheme = themes[prefs.getString("theme", "Folio")] ?: themes.getValue("Folio")) {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.systemBarsPadding().imePadding().padding(16.dp).verticalScroll(rememberScrollState())) {
                        TextButton({ finish() }) { Text(if(ar) "رجوع" else "‹ Back") }
                        Text(if(ar) "الفئات" else "Categories", style = MaterialTheme.typography.headlineMedium)
                        Text(if(ar) "نظّم مصروفاتك بالطريقة التي تناسبك" else "Make your spending categories yours.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(18.dp))
                        CategoryGrid(emptyList(), "", ar, manage = true, onSelect = {})
                    }
                }
                }
            }
        }
    }
}

@Composable
fun CategoryMark(category: Category) {
    val icon = category.icon.substringBefore('|')
    if (icon.isEmpty()) return
    val color = Color(category.icon.substringAfter('|',"").toLongOrNull() ?: hues[category.id % hues.size])
    Box(Modifier.size(36.dp).background(color.copy(alpha=.12f), CircleShape), contentAlignment=Alignment.Center) {
        val symbol = symbols[icon]
        if (symbol != null) Icon(symbol, null, tint=color)
        else Icon(painterResource(CategoryIconHelper.getDrawableRes(LocalContext.current,icon)), null, tint=color)
    }
}

@Composable
fun CategoryGrid(categories: List<Category>, selected: String, ar: Boolean, manage: Boolean = false, onSelect: (String)->Unit) {
    val db = AppDatabase.getInstance(LocalContext.current)
    var list by remember(categories) { mutableStateOf(categories) }
    var edit by remember { mutableStateOf<Category?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    LaunchedEffect(revision) { list = db.categoryDao().getAllCategories() }
    val add = Category(name = if(ar) "＋ جديد" else "＋ New",icon="")
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
        (listOf(add)+list).chunked(if(manage) 3 else 2).forEach { group ->
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                group.forEach { c ->
                    val active = selected == c.name
                    val tileColor by animateColorAsState(
                        if(active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        animationSpec = tween(220), label = "category selection")
                    Surface(onClick = {
                        if(manage || c.id == 0) edit = c else onSelect(c.name)
                    }, modifier=Modifier.weight(1f).animateContentSize(), shape=RoundedCornerShape(14.dp),
                        color=tileColor,
                        border=BorderStroke(1.dp, if(active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)) {
                        Column(Modifier.padding(8.dp).heightIn(min=54.dp), horizontalAlignment=Alignment.CenterHorizontally,
                            verticalArrangement=Arrangement.Center) {
                            CategoryMark(c)
                            Text(c.name, textAlign=TextAlign.Center, style=MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
    edit?.let { c -> CategoryEditor(db, c, ar, { edit=null }) { name ->
        revision++
        edit=null
        if(!manage) onSelect(name)
    } }
}

@Composable
private fun CategoryEditor(db:AppDatabase, c:Category, ar:Boolean, close:()->Unit, done:(String)->Unit) {
    val focusManager = LocalFocusManager.current
    var name by remember { mutableStateOf(if(c.id==0) "" else c.name) }
    var icon by remember { mutableStateOf(c.icon.substringBefore('|')) }
    var hue by remember { mutableStateOf(c.icon.substringAfter('|',"").toLongOrNull() ?: hues[c.id%hues.size]) }
    var query by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val choices = (CategoryIconHelper.AVAILABLE_ICONS + symbols.keys).filter {
        it.contains(query,true) || CategoryIconHelper.getDefaultTitleForIcon(it).contains(query,true)
    }
    AlertDialog(onDismissRequest=close, title={ Text(if(ar) "الفئة" else "Category") }, text={
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement=Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name,{ name=it.take(32) },singleLine=true,label={Text(if(ar) "الاسم" else "Name")},
                keyboardOptions=KeyboardOptions(imeAction=ImeAction.Done),
                keyboardActions=KeyboardActions(onDone={ focusManager.clearFocus() }),
                modifier=Modifier.fillMaxWidth())
            Row {
                hues.forEach { h ->
                    IconButton({ hue=h }, Modifier.weight(1f)) {
                        Box(Modifier.size(30.dp).background(Color(h),CircleShape),contentAlignment=Alignment.Center) {
                            if(hue==h) Icon(Icons.Default.Check,"Selected",tint=Color.White)
                        }
                    }
                }
            }
            FilterChip(icon.isBlank(), { icon="" }, { Text(if(ar) "بدون رمز" else "No icon") })
            OutlinedTextField(query,{query=it},singleLine=true,label={ Text(if(ar) "بحث" else "Search icons") },
                keyboardOptions=KeyboardOptions(imeAction=ImeAction.Done),
                keyboardActions=KeyboardActions(onDone={ focusManager.clearFocus() }),
                modifier=Modifier.fillMaxWidth())
            choices.chunked(5).forEach { row ->
                Row { row.forEach { key ->
                    IconButton({ icon=key },Modifier.size(46.dp).border(if(icon==key) 2.dp else 0.dp,
                        if(icon==key) Color(hue) else Color.Transparent,CircleShape)) {
                        CategoryMark(c.copy(icon="$key|$hue"))
                    }
                } }
            }
            if(c.id!=0) TextButton({deleting=true}) { Text(if(ar) "حذف" else "Delete") }
            if(error.isNotBlank()) Text(error,color=MaterialTheme.colorScheme.error)
        }
    },confirmButton={
        TextButton(enabled=name.isNotBlank(),onClick={
            scope.launch {
                val dao=db.categoryDao()
                val value=c.copy(name=name.trim(), icon="$icon|$hue")
                try {
                    db.withTransaction {
                        if(deleting) {
                            check(!dao.inUse(c.id))
                            dao.deleteCategory(c)
                        } else if(c.id==0) dao.insertCategory(value) else dao.updateCategory(value)
                    }
                    done(value.name)
                } catch (_:Exception) {
                    error=if(deleting) "Category in use" else "Choose a unique name"
                    deleting=false
                }
            }
        }) { Text(if(deleting) if(ar) "تأكيد الحذف" else "Confirm delete" else if(ar) "حفظ" else "Save") }
    }, dismissButton={TextButton(close){Text(if(ar) "إلغاء" else "Cancel")}})
}

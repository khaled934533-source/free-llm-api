package app.freellm.mobile
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.freellm.mobile.server.LocalApiService
import org.json.JSONObject
data class Provider(val name:String,val status:String,val count:Int,val base:String,val keyUrl:String,val tagline:String)
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{FreeLlmApp()}}}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun FreeLlmApp(){
 val ctx=LocalContext.current;val prefs=remember{ctx.getSharedPreferences("freellm",0)}
 var running by remember{mutableStateOf(false)};var url by remember{mutableStateOf("متوقف")}
 var base by remember{mutableStateOf(prefs.getString("provider_base","https://api.groq.com/openai/v1")?: "")}
 var key by remember{mutableStateOf(prefs.getString("provider_key","")?: "")}
 var search by remember{mutableStateOf("")}
 val providers=remember{try{val a=JSONObject(ctx.assets.open("status.json").bufferedReader().use{it.readText()}).getJSONArray("providers");(0 until a.length()).map{a.getJSONObject(it).let{p->Provider(p.optString("provider"),p.optString("status"),p.optInt("free_models_count"),p.optString("base_url"),p.optString("api_key_url"),p.optString("tagline"))}}}catch(_:Exception){emptyList()}}
 MaterialTheme(colorScheme=darkColorScheme(primary=androidx.compose.ui.graphics.Color(0xFFD8B66A),background=androidx.compose.ui.graphics.Color(0xFF101114),surface=androidx.compose.ui.graphics.Color(0xFF1B1D22))){
 Scaffold(topBar={TopAppBar(title={Text("Free LLM")})}){pad->LazyColumn(Modifier.fillMaxSize().padding(pad).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
 item{Text("دليل النماذج وخادم API",style=MaterialTheme.typography.headlineSmall);Text("خادم محلي لشبكة Wi-Fi فقط")}
 item{Card{Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
 Text("السيرفر المحلي",style=MaterialTheme.typography.titleLarge);Text(if(running)"● يعمل" else "○ متوقف");Text(url)
 Button(onClick={if(!running){prefs.edit().putString("provider_base",base).putString("provider_key",key).apply();ctx.startForegroundService(Intent(ctx,LocalApiService::class.java));running=true;url="جاري التشغيل…"}else{ctx.startService(Intent(ctx,LocalApiService::class.java).setAction(LocalApiService.ACTION_STOP));running=false;url="متوقف"}},modifier=Modifier.fillMaxWidth()){Text(if(running)"إيقاف السيرفر" else "تشغيل السيرفر")}
 OutlinedTextField(base,{base=it},label={Text("Provider Base URL")},modifier=Modifier.fillMaxWidth())
 OutlinedTextField(key,{key=it},label={Text("Provider API Key")},visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth())
 Text("API: /v1/chat/completions • Port: 8080")
 }}}
 item{OutlinedTextField(search,{search=it},label={Text("ابحث عن مزود")},modifier=Modifier.fillMaxWidth());Text("المزودون: "+providers.size)}
 items(providers.filter{it.name.contains(search,true)||it.tagline.contains(search,true)}){p->Card{Column(Modifier.padding(14.dp)){
 Text(p.name,style=MaterialTheme.typography.titleMedium);Text(p.count.toString()+" نموذج • "+p.status);Text(p.tagline);Text(p.base)
 TextButton(onClick={base=p.base;prefs.edit().putString("provider_base",base).apply()}){Text("اختيار المزود")}
 }}}
 }}
 }
}

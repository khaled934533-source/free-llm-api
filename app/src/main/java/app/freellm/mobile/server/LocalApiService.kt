package app.freellm.mobile.server
import android.app.*
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.content.Context
import fi.iki.elonen.NanoHTTPD
import org.json.JSONObject
import java.net.URL
import java.net.HttpURLConnection
class LocalApiService:Service(){
 private var server:LocalServer?=null
 override fun onCreate(){super.onCreate();if(Build.VERSION.SDK_INT>=26)getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("local_api","Local API",NotificationManager.IMPORTANCE_LOW))}
 override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
 if(intent?.action==ACTION_STOP){server?.stop();server=null;stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return START_NOT_STICKY}
 startForeground(41,notice("Starting local server"))
 try{if(server==null){val p=getSharedPreferences("freellm",0);val token=p.getString("server_token",null)?:java.util.UUID.randomUUID().toString().also{p.edit().putString("server_token",it).apply()};server=LocalServer(token,p.getString("provider_base","https://api.groq.com/openai/v1")!!,p.getString("provider_key","")!!);server!!.start(NanoHTTPD.SOCKET_READ_TIMEOUT,false)}
 val ip=java.net.NetworkInterface.getNetworkInterfaces().toList().flatMap{it.inetAddresses.toList()}.firstOrNull{!it.isLoopbackAddress&&it is java.net.Inet4Address}?.hostAddress?:"127.0.0.1";getSharedPreferences("freellm",0).edit().putString("server_url","http://"+ip+":8080").apply();getSystemService(NotificationManager::class.java).notify(41,notice("Running at http://"+ip+":8080"))
 }catch(_:Exception){server?.stop();server=null;stopSelf()};return START_STICKY}
 override fun onDestroy(){server?.stop();server=null;super.onDestroy()}
 override fun onBind(i:Intent?):IBinder?=null
 private fun notice(msg:String):Notification{val pi=PendingIntent.getService(this,42,Intent(this,LocalApiService::class.java).setAction(ACTION_STOP),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);val b=if(Build.VERSION.SDK_INT>=26)Notification.Builder(this,"local_api")else Notification.Builder(this);return b.setContentTitle("Free LLM Server").setContentText(msg).setSmallIcon(android.R.drawable.stat_sys_upload_done).addAction(0,"Stop",pi).setOngoing(true).build()}
 companion object{const val ACTION_STOP="app.freellm.STOP"}
}
private class LocalServer(private val token:String,private val base:String,private val apiKey:String):NanoHTTPD("0.0.0.0",8080){
 override fun serve(s:IHTTPSession):Response{
 val headers=mapOf("Access-Control-Allow-Origin" to "*","Access-Control-Allow-Headers" to "Authorization, Content-Type","Access-Control-Allow-Methods" to "GET, POST, OPTIONS")
 if(s.method==Method.OPTIONS)return reply(Response.Status.NO_CONTENT,"","text/plain",headers)
 if(s.uri=="/health")return reply(Response.Status.OK,JSONObject().put("status","ok").toString(),"application/json",headers)
 if((s.headers["authorization"]?:"")!="Bearer "+token)return reply(Response.Status.UNAUTHORIZED,"""{"error":"Unauthorized"}""","application/json",headers)
 if(s.uri=="/v1/models"&&s.method==Method.GET)return reply(Response.Status.OK,JSONObject().put("object","list").put("data",org.json.JSONArray()).toString(),"application/json",headers)
 if(s.uri=="/v1/chat/completions"&&s.method==Method.POST){if(apiKey.isBlank())return reply(Response.Status.BAD_REQUEST,"""{"error":"Configure provider API key"}""","application/json",headers)
 return try{val m=HashMap<String,String>();s.parseBody(m);val c=URL(base.trimEnd('/')+"/chat/completions").openConnection() as HttpURLConnection;c.requestMethod="POST";c.connectTimeout=20000;c.readTimeout=120000;c.doOutput=true;c.setRequestProperty("Authorization","Bearer "+apiKey);c.setRequestProperty("Content-Type","application/json");c.outputStream.use{it.write((m["postData"]?:"{}").toByteArray())};val code=c.responseCode;val stream=if(code>=400)c.errorStream else c.inputStream;reply(if(code in 200..299)Response.Status.OK else Response.Status.INTERNAL_ERROR,stream?.bufferedReader()?.use{it.readText()}?:"{}","application/json",headers)}catch(e:Exception){reply(Response.Status.INTERNAL_ERROR,JSONObject().put("error",e.message?:"Proxy error").toString(),"application/json",headers)}
 }
 return reply(Response.Status.NOT_FOUND,"""{"error":"Not found"}""","application/json",headers)
 }
 private fun reply(st:Response.IStatus,body:String,mime:String,h:Map<String,String>)=newFixedLengthResponse(st,mime,body).also{r->h.forEach{(k,v)->r.addHeader(k,v)}}
}

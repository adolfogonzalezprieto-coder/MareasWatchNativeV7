package com.example.mareasv6

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mareasv6.data.*
import com.example.mareasv6.ui.*
import java.time.LocalTime
import java.time.ZoneId

enum class Screen { HOME, TIDES, WEATHER, SEA, UV }
private val Bg=Color(0xFF020617);private val Panel=Color(0xFF0F172A);private val Cyan=Color(0xFF22D3EE);private val Purple=Color(0xFFA78BFA);private val Green=Color(0xFF10B981);private val Amber=Color(0xFFFBBF24);private val Muted=Color(0xFF94A3B8);private val Madrid=ZoneId.of("Europe/Madrid")
class MainActivity:ComponentActivity(){override fun onCreate(b:Bundle?){super.onCreate(b);setContent{App()}}}
@Composable fun App(vm:MainViewModel= viewModel()){val state by vm.state.collectAsState();var screen by remember{mutableStateOf(Screen.HOME)};val watch=LocalContext.current.packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH);val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){vm.refresh()};LaunchedEffect(Unit){permission.launch(Manifest.permission.ACCESS_FINE_LOCATION)};MaterialTheme{Surface(Modifier.fillMaxSize(),color=Bg){when(val s=state){UiState.Gps->Wait("Buscando GPS...");UiState.Loading->Wait("Cargando datos...");is UiState.Error->Error(s.text,vm::refresh);is UiState.Ready->Shell(s.data,screen,{screen=it},watch,vm::refresh)}}}}
@Composable private fun Wait(t:String)=Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){CircularProgressIndicator(color=Cyan);Spacer(Modifier.height(10.dp));Text(t,color=Color.White,fontWeight=FontWeight.Bold)}}
@Composable private fun Error(t:String,r:()->Unit)=Box(Modifier.fillMaxSize().padding(24.dp),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Text(t,color=Color.White,textAlign=TextAlign.Center);Button(onClick=r){Text("Reintentar")}}}
@Composable private fun Shell(d:AppData,s:Screen,go:(Screen)->Unit,w:Boolean,refresh:()->Unit){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(if(w)12.dp else 24.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(if(s==Screen.HOME)"GPS · ${d.tide.station}" else "‹  GPS · ${d.tide.station}",color=if(s==Screen.HOME)Green else Cyan,fontSize=if(w)8.sp else 12.sp,modifier=Modifier.clickable{go(Screen.HOME)},textAlign=TextAlign.Center);Spacer(Modifier.height(6.dp));when(s){Screen.HOME->Home(d,go,w);Screen.TIDES->Tides(d,w);Screen.WEATHER->Weather(d,w);Screen.SEA->Sea(d,w);Screen.UV->Uv(d,w)};Spacer(Modifier.height(10.dp));Tabs(s,go,w);if(!w){Spacer(Modifier.height(10.dp));TextButton(onClick=refresh){Text("Actualizar GPS")}}}}
@Composable private fun Home(d:AppData,go:(Screen)->Unit,w:Boolean){Text("${if(d.tide.rising)"FLUJO ↑" else "REFLUJO ↓"}",color=Cyan,fontWeight=FontWeight.Bold,fontSize=if(w)10.sp else 16.sp);Text("${"%.2f".format(d.tide.currentHeight)} m",color=Color.White,fontWeight=FontWeight.Black,fontSize=if(w)30.sp else 48.sp);d.tide.next?.let{Text("${if(it.type.lowercase().startsWith("pl"))"Pleamar" else "Bajamar"} ${it.localTime}",color=Cyan,fontSize=if(w)10.sp else 15.sp)};Spacer(Modifier.height(8.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){HomeCard("VIENTO","${"%.0f".format(d.wind)} km/h",Cyan,Modifier.weight(1f)){go(Screen.WEATHER)};HomeCard("OLEAJE","${"%.1f".format(d.wave)} m",Purple,Modifier.weight(1f)){go(Screen.SEA)}};Spacer(Modifier.height(7.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){HomeCard("TEMP.","${"%.0f".format(d.temperature)}°C",Amber,Modifier.weight(1f)){go(Screen.WEATHER)};HomeCard("MAREAS","Ver gráfica",Purple,Modifier.weight(1f)){go(Screen.TIDES)}};Spacer(Modifier.height(7.dp));HomeCard("RADIACIÓN UV","UV ${"%.1f".format(d.uv)} · ${uvLevel(d.uv)}",Amber,Modifier.fillMaxWidth()){go(Screen.UV)}}
@Composable private fun HomeCard(a:String,b:String,c:Color,m:Modifier,on:()->Unit){Card(m.clickable(onClick=on),colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(14.dp)){Column(Modifier.padding(12.dp)){Text(a,color=c,fontSize=9.sp,fontWeight=FontWeight.Bold);Text(b,color=Color.White,fontSize=13.sp,fontWeight=FontWeight.Bold)}}}
@Composable private fun Tides(d:AppData,w:Boolean){Title("MAREAS 24 HORAS",Cyan,w);Graph(d.tide.curve,Modifier.fillMaxWidth().height(if(w)120.dp else 240.dp));Axis(w);Spacer(Modifier.height(8.dp));d.tide.events.takeLast(2).forEach{e->Stat(if(e.type.lowercase().startsWith("pl"))"↗ Pleamar" else "↘ Bajamar","${e.localTime}  ${"%.2f".format(e.height)} m",if(e.type.lowercase().startsWith("pl"))Cyan else Amber)} }
@Composable private fun Weather(d:AppData,w:Boolean){Title("TIEMPO Y VIENTO",Cyan,w);Big("☀", "${"%.0f".format(d.temperature)}°", "Sens. ${"%.0f".format(d.apparent)}°",Amber);Spacer(Modifier.height(10.dp));Stat("Viento ${compass(d.windDirection)}","${"%.0f".format(d.wind)} km/h · Rachas ${"%.0f".format(d.gusts)}",Cyan);Spacer(Modifier.height(8.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){Mini("UV","${"%.1f".format(d.uv)}",Amber,Modifier.weight(1f));Mini("Humedad","${d.humidity}%",Cyan,Modifier.weight(1f));Mini("Presión","${"%.0f".format(d.pressure)}",Purple,Modifier.weight(1f))}}
@Composable private fun Sea(d:AppData,w:Boolean){Title("OLEAJE Y MAR",Purple,w);Stat("≈ Estado del mar",seaState(d.wave),Green);Spacer(Modifier.height(12.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){BigMetric("ALTURA OLAS","${"%.1f".format(d.wave)} m",Cyan,Modifier.weight(1f));BigMetric("PERÍODO","${"%.0f".format(d.wavePeriod)} s",Purple,Modifier.weight(1f))};Spacer(Modifier.height(8.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){Mini("Agua","${"%.0f".format(d.seaTemperature)}°C",Cyan,Modifier.weight(1f));Mini("Mar fondo","${"%.1f".format(d.swell)} m",Purple,Modifier.weight(1f))}}
@Composable private fun Uv(d:AppData,w:Boolean){Title("ÍNDICE RAYOS UV",Amber,w);Spacer(Modifier.height(8.dp));Box(Modifier.size(if(w)130.dp else 190.dp).background(Color(0xFF111111),CircleShape),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Text("☀ UV INDEX",color=Amber,fontWeight=FontWeight.Bold);Text("${"%.1f".format(d.uv)}",color=Color.White,fontSize=if(w)34.sp else 48.sp,fontWeight=FontWeight.Black);Text(uvLevel(d.uv),color=Green)}};Spacer(Modifier.height(12.dp));Stat("Tiempo máx. sin crema",uvTime(d.uv),Amber);Spacer(Modifier.height(8.dp));Stat("Protección recomendada",uvAdvice(d.uv),Green)}
@Composable private fun Tabs(s:Screen,go:(Screen)->Unit,w:Boolean){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly){Tab("⌂",Screen.HOME,s,go);Tab("≈",Screen.TIDES,s,go);Tab("☀",Screen.WEATHER,s,go);Tab("≋",Screen.SEA,s,go);Tab("UV",Screen.UV,s,go)}}
@Composable private fun Tab(t:String,x:Screen,s:Screen,go:(Screen)->Unit){Box(Modifier.size(38.dp).background(if(x==s)Cyan else Panel,CircleShape).clickable{go(x)},contentAlignment=Alignment.Center){Text(t,color=if(x==s)Bg else Muted,fontWeight=FontWeight.Bold,fontSize=10.sp)}}
@Composable private fun Title(t:String,c:Color,w:Boolean)=Text(t,color=c,fontWeight=FontWeight.Bold,fontSize=if(w)14.sp else 22.sp)
@Composable private fun Stat(a:String,b:String,c:Color){Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Panel)){Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.SpaceBetween){Text(a,color=c,fontWeight=FontWeight.Bold,fontSize=11.sp);Text(b,color=Color.White,fontWeight=FontWeight.Bold,fontSize=11.sp)}}}
@Composable private fun Mini(a:String,b:String,c:Color,m:Modifier){Card(m,colors=CardDefaults.cardColors(containerColor=Panel)){Column(Modifier.padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(a,color=Muted,fontSize=9.sp);Text(b,color=c,fontWeight=FontWeight.Bold,fontSize=12.sp)}}}
@Composable private fun BigMetric(a:String,b:String,c:Color,m:Modifier){Card(m,colors=CardDefaults.cardColors(containerColor=Panel)){Column(Modifier.padding(16.dp)){Text(a,color=Muted,fontSize=9.sp);Text(b,color=c,fontSize=24.sp,fontWeight=FontWeight.Black)}}}
@Composable private fun Big(icon:String,value:String,sub:String,c:Color){Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Panel)){Row(Modifier.fillMaxWidth().padding(18.dp),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){Text(icon,color=c,fontSize=36.sp);Column{Text(value,color=Color.White,fontSize=32.sp,fontWeight=FontWeight.Black);Text(sub,color=Muted,fontSize=10.sp)}}}}
@Composable private fun Axis(w:Boolean)=Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){listOf("00","06","12","18","24").forEach{Text(it,color=Muted,fontSize=if(w)7.sp else 10.sp)}}
@Composable private fun Graph(p:List<TidePoint>,m:Modifier){Canvas(m.background(Panel,RoundedCornerShape(18.dp)).padding(10.dp)){if(p.size<2)return@Canvas;val lo=p.minOf{it.height};val hi=p.maxOf{it.height};val rg=(hi-lo).coerceAtLeast(.1);fun x(h:Double)=((h/24)*size.width).toFloat();fun y(v:Double)=size.height-(((v-lo)/rg)*size.height).toFloat();val path=Path();p.forEachIndexed{i,q->if(i==0)path.moveTo(x(q.hour),y(q.height))else path.lineTo(x(q.hour),y(q.height))};drawPath(path,Cyan,style=Stroke(3.dp.toPx()));val n=LocalTime.now(Madrid);val h=n.hour+n.minute/60.0;val ix=(h*4).toInt().coerceIn(0,p.size-2);val f=h*4-ix;val v=p[ix].height+(p[ix+1].height-p[ix].height)*f;drawLine(Color.White.copy(.45f),Offset(x(h),0f),Offset(x(h),size.height),1.dp.toPx());drawCircle(Color.White,5.dp.toPx(),Offset(x(h),y(v)));drawCircle(Cyan,3.dp.toPx(),Offset(x(h),y(v)))}}
private fun uvLevel(v:Double)=when{v<3->"Bajo";v<6->"Moderado";v<8->"Alto";v<11->"Muy alto";else->"Extremo"}
private fun uvTime(v:Double)=when{v<3->"> 60 min";v<6->"40 min";v<8->"25 min";v<11->"15 min";else->"10 min"}
private fun uvAdvice(v:Double)=if(v<3)"Riesgo bajo. Protección básica." else "Usa crema, gafas y evita horas centrales."
private fun seaState(v:Double)=when{v<.1->"Calma";v<.5->"Mar rizada / óptima";v<1.25->"Marejadilla";v<2.5->"Marejada";else->"Mar fuerte"}
private fun compass(d:Double)=arrayOf("N","NE","E","SE","S","SW","W","NW")[((d/45).toInt()+8)%8]

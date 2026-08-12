package com.example.mareasv6.data
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.*
class Repository {
 private val zone=ZoneId.of("Europe/Madrid");private val df=DateTimeFormatter.ISO_LOCAL_DATE;private val tf=DateTimeFormatter.ofPattern("HH:mm")
 suspend fun load(lat:Double,lon:Double):AppData=coroutineScope {
  val station=Apis.ihm.stations().estaciones.puertos.minByOrNull{distance(lat,lon,it.lat.toDouble(),it.lon.toDouble())}?:error("No hay estación IHM")
  val td=async{Apis.ihm.tides(id=station.id)};val wd=async{Apis.weather.current(lat,lon)};val md=async{Apis.marine.current(lat,lon)}
  val tr=td.await().mareas;val today=LocalDate.now(zone);val now=LocalTime.now(zone);val hour=now.hour+now.minute/60.0
  val events=tr.datos.marea.mapNotNull{localEvent(it,tr.fecha)}.filter{it.localDate==today.format(df)}.sortedBy{it.hourDecimal}
  if(events.size<2)error("IHM no devolvió mareas suficientes para hoy")
  val anchors=anchors(events);val curve=(0..96).map{val h=it/4.0;TidePoint(h,interp(anchors,h))};val ch=interp(anchors,hour);val rising=interp(anchors,(hour+.1).coerceAtMost(24.0))>=ch;val next=events.firstOrNull{it.hourDecimal>hour}
  val w=wd.await().current;val m=md.await().current
  AppData(lat,lon,TideView("${tr.puerto} (IHM ${station.id})",curve,ch,rising,next,events),w?.temperature_2m?:0.0,w?.apparent_temperature?:0.0,w?.relative_humidity_2m?:0,w?.surface_pressure?:0.0,w?.uv_index?:0.0,w?.weather_code?:0,w?.wind_speed_10m?:0.0,w?.wind_direction_10m?:0.0,w?.wind_gusts_10m?:0.0,m?.wave_height?:0.0,m?.wave_period?:0.0,m?.wave_direction?:0.0,m?.swell_wave_height?:0.0,m?.ocean_current_velocity?:0.0,m?.sea_surface_temperature?:0.0)
 }
 private fun localEvent(r:IhmEvent,responseDate:String?):LocalTideEvent?{val d=parseDate(r.fecha?:responseDate?:return null)?:return null;val t=parseTime(r.hora)?:return null;val l=LocalDateTime.of(d,t).atZone(ZoneOffset.UTC).withZoneSameInstant(zone);return LocalTideEvent(l.toLocalDate().format(df),l.toLocalTime().format(tf),r.tipo,r.altura,l.hour+l.minute/60.0)}
 private fun parseDate(v:String):LocalDate?{val c=v.trim().substringBefore("T").substringBefore(" ");return listOf(DateTimeFormatter.ISO_LOCAL_DATE,DateTimeFormatter.ofPattern("dd/MM/yyyy"),DateTimeFormatter.ofPattern("dd-MM-yyyy"),DateTimeFormatter.ofPattern("yyyy/MM/dd")).firstNotNullOfOrNull{runCatching{LocalDate.parse(c,it)}.getOrNull()}}
 private fun parseTime(v:String):LocalTime?=listOf("H:mm","HH:mm","H:mm:ss","HH:mm:ss").firstNotNullOfOrNull{runCatching{LocalTime.parse(v.trim(),DateTimeFormatter.ofPattern(it))}.getOrNull()}
 private fun anchors(e:List<LocalTideEvent>):List<Pair<Double,Double>>{val a=e.map{it.hourDecimal to it.height}.toMutableList();if(a.first().first>0)a.add(0,0.0 to a.first().second);if(a.last().first<24)a.add(24.0 to a.last().second);return a}
 private fun interp(a:List<Pair<Double,Double>>,h:Double):Double{val p=a.zipWithNext().firstOrNull{h>=it.first.first&&h<=it.second.first}?:return a.last().second;val f=((h-p.first.first)/(p.second.first-p.first.first)).coerceIn(0.0,1.0);return p.first.second+(p.second.second-p.first.second)*(1-cos(PI*f))/2}
 private fun distance(a:Double,b:Double,c:Double,d:Double):Double{val r=6371.0;val p=Math.toRadians(c-a);val q=Math.toRadians(d-b);val x=sin(p/2).pow(2)+cos(Math.toRadians(a))*cos(Math.toRadians(c))*sin(q/2).pow(2);return 2*r*asin(sqrt(x))}
}

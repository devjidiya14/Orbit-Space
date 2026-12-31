package com.example.mycloner

import android.content.Context
import java.util.UUID

data class CloneRecord(val packageName:String,val alias:String,val cloneId:String)
class CloneStore(context:Context) {
 private val prefs=context.getSharedPreferences("orbit_clone_registry",Context.MODE_PRIVATE)
 fun get(pkg:String):CloneRecord? { val a=prefs.getString("$pkg.alias",null)?:return null;val id=prefs.getString("$pkg.id",null)?:return null;return CloneRecord(pkg,a,id) }
 fun save(pkg:String,alias:String):CloneRecord {val r=CloneRecord(pkg,alias,get(pkg)?.cloneId?:UUID.randomUUID().toString());prefs.edit().putString("$pkg.alias",r.alias).putString("$pkg.id",r.cloneId).apply();return r}
 fun remove(pkg:String){prefs.edit().remove("$pkg.alias").remove("$pkg.id").remove("$pkg.note").remove("$pkg.hidden").apply()}
 fun setHidden(pkg:String,v:Boolean){prefs.edit().putBoolean("$pkg.hidden",v).apply()}
 fun isHidden(pkg:String)=prefs.getBoolean("$pkg.hidden",false)
 fun setNote(pkg:String,n:String){prefs.edit().putString("$pkg.note",n).apply()}
 fun getNote(pkg:String)=prefs.getString("$pkg.note","")?: ""
 fun setDeviceLabel(label:String){prefs.edit().putString("device.profile.label",label).apply()}
 fun getDeviceLabel()=prefs.getString("device.profile.label","")?: ""
}

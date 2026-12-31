package com.example.mycloner

import android.app.*
import android.app.admin.DevicePolicyManager
import android.content.*
import android.content.pm.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.Gravity
import android.widget.*
import rikka.shizuku.Shizuku

class MainActivity : Activity() {
 private val store by lazy { CloneStore(this) }
 private val launcher by lazy { getSystemService(LauncherApps::class.java) }
 private lateinit var body: LinearLayout
 private lateinit var title: TextView
 private var page="Home"
 private var grid=true
 private var systemApps=true
 private val bg=Color.rgb(246,241,231); private val surface=Color.rgb(255,253,248)
 private val ink=Color.rgb(36,26,18); private val muted=Color.rgb(125,113,101); private val accent=Color.rgb(244,90,11)
 private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
  if(requestCode==7001) runOnUiThread { toast(if(grantResult==PackageManager.PERMISSION_GRANTED) "Shizuku permission granted" else "Shizuku permission denied"); if(page=="Settings")render() }
 }
 override fun onCreate(b:Bundle?){super.onCreate(b); Shizuku.addRequestPermissionResultListener(shizukuPermissionListener); shell(); render()}
 override fun onDestroy(){Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener);super.onDestroy()}
 override fun onResume(){super.onResume();if(::body.isInitialized)render()}
 private fun shell(){
  val root=LinearLayout(this).apply{orientation=1;setBackgroundColor(bg)}
  val head=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;setPadding(d(18),d(14),d(18),d(8))}
  head.addView(txt("◈",26,accent,true));head.addView(txt("  ORBIT SPACE",20,ink,true),LinearLayout.LayoutParams(0,-2,1f))
  head.addView(txt("⋮",24,ink).apply{setOnClickListener{info("Orbit Space","Work-profile app manager • Version 0.3.0")}})
  root.addView(head);title=txt("",23,ink,true).apply{setPadding(d(18),d(8),d(18),d(10))};root.addView(title)
  val sc=ScrollView(this);body=LinearLayout(this).apply{orientation=1;setPadding(d(14),d(4),d(14),d(14))};sc.addView(body);root.addView(sc,LinearLayout.LayoutParams(-1,0,1f))
  val nav=LinearLayout(this).apply{gravity=Gravity.CENTER;background=shape(surface,20);setPadding(d(4),d(5),d(4),d(5))}
  listOf("Home","Hidden","Settings").forEach{n->nav.addView(txt(when(n){"Home"->"⌂\nHome";"Hidden"->"◉\nHidden";else->"⚙\nSettings"},12,ink).apply{gravity=Gravity.CENTER;setPadding(d(16),d(6),d(16),d(6));setOnClickListener{page=n;render()}},LinearLayout.LayoutParams(0,-2,1f))}
  root.addView(nav,LinearLayout.LayoutParams(-1,-2).apply{setMargins(d(12),d(4),d(12),d(10))});setContentView(root)
 }
 private fun render(){title.text=when(page){"Home"->"Your clones";"Hidden"->"Hidden clones";else->"Settings"};body.removeAllViews();when(page){"Home"->home(false);"Hidden"->home(true);"Add clone"->addPage();else->settings()}}
 private fun home(hidden:Boolean){
  val w=workUser()
  val gms=if(w!=null&&hasPkg("com.google.android.gms",w))"available in work profile" else "not detected (ROM dependent)"
  body.addView(card().apply{addView(txt(if(w==null)"Work profile not detected. Set up a managed profile to begin." else "Work profile detected\nNetwork: same device connection by default\nGoogle Play services: "+gms,13,ink))})
  if(!hidden){body.addView(btn("+  Add clone",true){page="Add clone";addPage()},top(d(10)));val bar=LinearLayout(this).apply{gravity=Gravity.END};bar.addView(btn(if(grid)"Grid ✓" else "Grid",false){grid=true;render()});bar.addView(btn(if(!grid)"List ✓" else "List",false){grid=false;render()});body.addView(bar)}
  val apps=installedApps().filter{a->w!=null&&isInstalled(a.packageName,w)&&store.isHidden(a.packageName)==hidden}
  if(apps.isEmpty())body.addView(card().apply{addView(txt(if(hidden)"No hidden clones yet" else "No clones yet\nTap + and pick an app to create a copy.",14,muted))},top(d(10)))
  apps.forEach{a->val pkg=a.packageName;val name=store.get(pkg)?.alias?:a.loadLabel(packageManager).toString();body.addView(card().apply{addView(txt(name,16,ink,true));addView(txt(pkg,11,muted));addView(btn("Manage clone",false){menu(a,w!!)},top(d(7)))},top(d(8)))}
 }
 private fun addPage(){
  body.removeAllViews();body.addView(txt("Add clone",22,ink,true))
  val input=EditText(this).apply{hint="Search apps by name";setSingleLine();background=shape(surface,24);setPadding(d(14),d(12),d(14),d(12))}
  body.addView(input,top(d(10)));val toggle=CheckBox(this).apply{text="Show system apps";setTextColor(ink);isChecked=systemApps};body.addView(toggle)
  val list=LinearLayout(this).apply{orientation=1};body.addView(list)
  fun fill(){list.removeAllViews();installedApps().filter{(systemApps||it.flags and ApplicationInfo.FLAG_SYSTEM==0)&&it.loadLabel(packageManager).toString().contains(input.text.toString(),true)}.forEach{a->list.addView(card().apply{val line=LinearLayout(this@MainActivity).apply{gravity=Gravity.CENTER_VERTICAL};line.addView(ImageView(this@MainActivity).apply{setImageDrawable(a.loadIcon(packageManager));scaleType=ImageView.ScaleType.FIT_CENTER},LinearLayout.LayoutParams(d(42),d(42)));val labels=LinearLayout(this@MainActivity).apply{orientation=1;addView(txt(a.loadLabel(packageManager).toString(),15,ink,true));addView(txt(a.packageName,10,muted))};line.addView(labels,LinearLayout.LayoutParams(0,-2,1f));addView(line);addView(btn("Clone",true){val w=workUser();if(w==null)setup() else send(Intent(ACTION_INSTALL).putExtra(EXTRA_PACKAGE,a.packageName))},top(d(5)))},top(d(6)))}}
  input.addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,st:Int,c:Int,a:Int){};override fun onTextChanged(s:CharSequence?,st:Int,b:Int,c:Int){fill()};override fun afterTextChanged(e:android.text.Editable?){}})
  toggle.setOnCheckedChangeListener{_,v->systemApps=v;fill()};fill()
 }
 private fun settings(){
  section("DISPLAY");body.addView(card().apply{addView(txt("Clones on Home",15,ink,true));addView(btn(if(grid)"Grid ✓" else "Grid",false){grid=true;render()});addView(btn(if(!grid)"List ✓" else "List",false){grid=false;render()});addView(CheckBox(this@MainActivity).apply{text="Show system apps in Add clone";setTextColor(ink);isChecked=systemApps;setOnCheckedChangeListener{_,v->systemApps=v}})},top(d(5)))
  section("MOVE COPIES");setting("Import a copy","From a file made with Export"){info("Import a copy","Import/export app-data transfer is not yet implemented.")}
  section("THIS PHONE");setting("Phone & engines","Work profile and Google Play services"){val w=workUser();info("Phone & engines",if(w==null)"Work profile not detected." else "Work profile detected. Google Play services: "+if(hasPkg("com.google.android.gms",w))"available" else "not detected")}
  section("ADVANCED")
  setting("Shizuku","Check service status and grant Orbit Space permission"){showShizuku()}
  setting("Device spoofing","Custom profile labels (display only)"){showDeviceProfileInfo()}
  section("MORE");setting("Privacy policy","Privacy information"){info("Privacy policy","Clone labels, notes and visibility preferences are stored locally.")}
  setting("Terms & conditions","Use copies responsibly"){info("Terms","Use copies only for accounts you own and where app rules and local law allow.")}
  setting("Check for updates","Open GitHub Actions"){startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/devjidiya14/Orbit-Space/actions")))}
  setting("Save log for support","Device and profile diagnostics"){info("Support log","Android "+Build.VERSION.RELEASE+" • "+Build.MODEL+" • Work profile "+if(workUser()==null)"not detected" else "detected")}
  setting("About","Orbit Space 0.3.0"){info("About","Orbit Space • Work-profile app manager")}
 }

 private fun shizukuRunning()=try{Shizuku.pingBinder()}catch(_:Throwable){false}
 private fun showShizuku(){
  val running=shizukuRunning()
  val granted=running && try{Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED}catch(_:Throwable){false}
  val message=when{!running->"Shizuku service is not running. Start Shizuku first, then return here and check again. Android 10 non-root setup normally requires a PC and ADB after every reboot.";granted->"Shizuku is connected and Orbit Space has permission. Service UID: "+(try{Shizuku.getUid().toString()}catch(_:Throwable){"unknown"});else->"Shizuku is running, but Orbit Space permission has not been granted."}
  val builder=AlertDialog.Builder(this).setTitle("Shizuku").setMessage(message).setNegativeButton("Close",null)
  if(running&&!granted)builder.setPositiveButton("Grant permission"){_,_->try{if(Shizuku.isPreV11())toast("Please update Shizuku to a supported version.")else Shizuku.requestPermission(7001)}catch(e:Throwable){info("Shizuku error",e.message?:"Could not request permission")}}
  else builder.setPositiveButton(if(running)"Refresh" else "Open Shizuku"){_,_->if(!running){val launch=packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api");if(launch!=null)startActivity(launch)else startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://shizuku.rikka.app/download/")))}else showShizuku()}
  builder.show()
 }
 private fun showDeviceProfileInfo(){
  val e=EditText(this).apply{hint="Example: Orbit Profile 01";setText(store.getDeviceLabel())}
  AlertDialog.Builder(this).setTitle("Device profile label").setMessage("This is an Orbit Space label saved locally. Android 10 does not let an ordinary app change the real device model, IMEI, serial number or the identity reported to other apps per clone. Shizuku does not bypass those platform restrictions.").setView(e).setNegativeButton("Close",null).setPositiveButton("Save label"){_,_->store.setDeviceLabel(e.text.toString());toast("Profile label saved (Orbit Space only).")}.show()
 }
 private fun menu(a:ApplicationInfo,w:UserHandle){val p=a.packageName;val n=store.get(p)?.alias?:a.loadLabel(packageManager).toString()
  val items=arrayOf("Open","Select","Copy","Rename","Add note","Add to home screen","Hide","Force stop","Repair app","Export","Clear data","Remove","Delete permanently")
  AlertDialog.Builder(this).setTitle(n).setItems(items){_,i->when(i){
   0->try{val x=launcher.getActivityList(p,w).firstOrNull();if(x==null)toast("Launcher activity not found")else launcher.startMainActivity(x.componentName,w,null,null)}catch(e:Exception){toast("Cannot open clone")}
   1->info("Select","Selection mode is reserved for batch actions.")
   2->info("Copy","Android 10 supports one install of each package in this managed work profile. A second copy needs a separate Android user/profile.")
   3->rename(p,n)
   4->note(p)
   5->info("Home screen","Launcher shortcut pinning is not connected yet.")
   6->{store.setHidden(p,true);render()}
   7->info("Force stop","Requires a privileged profile-owner operation; not connected in this build.")
   8->info("Repair app","Repair/reinstall is not connected yet. Remove and recreate the copy if necessary.")
   9->info("Export","Portable app-data export is not implemented yet.")
   10->info("Clear data","Needs managed-profile owner integration; not connected yet.")
   11,12->AlertDialog.Builder(this).setTitle("Remove "+n+"?").setMessage("Only the work-profile copy will be removed.").setNegativeButton("Cancel",null).setPositiveButton("Remove"){_,_->send(Intent(ACTION_REMOVE).putExtra(EXTRA_PACKAGE,p));store.remove(p)}.show()
  }}.setNegativeButton("Close",null).show()
 }
 private fun rename(p:String,n:String){val e=EditText(this).apply{setText(n)};AlertDialog.Builder(this).setTitle("Rename clone").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->if(e.text.isNotBlank()){store.save(p,e.text.toString());render()}}.show()}
 private fun note(p:String){val e=EditText(this).apply{hint="Add a note";setText(store.getNote(p))};AlertDialog.Builder(this).setTitle("Add note").setView(e).setNegativeButton("Cancel",null).setPositiveButton("Save"){_,_->store.setNote(p,e.text.toString());toast("Note saved")}.show()}
 private fun setup(){val d=getSystemService(DevicePolicyManager::class.java);if(!d.isProvisioningAllowed(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE)){info("Work profile","Android does not currently allow work-profile setup.");return};startActivity(Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE).putExtra(DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,ComponentName(this,AdminReceiver::class.java)))}
 private fun send(i:Intent){try{startActivity(i.addCategory(Intent.CATEGORY_DEFAULT))}catch(e:Exception){info("Bridge unavailable","Work-profile BridgeActivity was not found. Turn the work profile ON, then run Set up / Check Work Profile again. "+(e.message?:"Activity not found"))}}
 private fun workUser():UserHandle?=try{getSystemService(UserManager::class.java).userProfiles.firstOrNull{it!=Process.myUserHandle()}}catch(_:Exception){null}
 private fun installedApps()=try{packageManager.getInstalledApplications(PackageManager.GET_META_DATA).filter{it.packageName!=packageName && it.enabled}.distinctBy{it.packageName}.sortedBy{it.loadLabel(packageManager).toString().lowercase()}}catch(_:Exception){emptyList()}
 private fun isInstalled(p:String,w:UserHandle)=try{launcher.getApplicationInfo(p,0,w);true}catch(_:Exception){false}
 private fun hasPkg(p:String,w:UserHandle)=isInstalled(p,w)
 private fun setting(t:String,s:String,f:()->Unit){body.addView(card().apply{addView(txt(t,15,ink,true));addView(txt(s,12,muted));setOnClickListener{f()}},top(d(6)))}
 private fun section(s:String){body.addView(txt(s,12,muted,true).apply{setPadding(d(4),d(12),0,d(4))})}
 private fun card()=LinearLayout(this).apply{orientation=1;setPadding(d(14),d(13),d(14),d(13));background=shape(surface,20)}
 private fun txt(s:String,z:Int,c:Int,b:Boolean=false)=TextView(this).apply{text=s;textSize=z.toFloat();setTextColor(c);if(b)setTypeface(null,Typeface.BOLD)}
 private fun btn(s:String,primary:Boolean,f:()->Unit)=Button(this).apply{text=s;isAllCaps=false;textSize=14f;setTextColor(if(primary)Color.WHITE else ink);background=shape(if(primary)accent else bg,24);setOnClickListener{f()}}
 private fun shape(c:Int,r:Int)=GradientDrawable().apply{setColor(c);cornerRadius=d(r).toFloat();setStroke(d(1),Color.rgb(233,224,208))}
 private fun top(v:Int)=LinearLayout.LayoutParams(-1,-2).apply{topMargin=v}
 private fun d(v:Int)=(v*resources.displayMetrics.density).toInt()
 private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
 private fun info(t:String,m:String)=AlertDialog.Builder(this).setTitle(t).setMessage(m).setPositiveButton("OK",null).show()
 companion object{const val ACTION_INSTALL="com.example.mycloner.CLONE";const val ACTION_REMOVE="com.example.mycloner.REMOVE";const val EXTRA_PACKAGE="pkg";const val EXTRA_APK_PATHS="apk_paths"}
}

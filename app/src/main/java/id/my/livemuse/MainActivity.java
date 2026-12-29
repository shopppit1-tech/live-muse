package id.my.livemuse;
import android.*;import android.app.*;import android.content.*;import android.content.pm.PackageManager;import android.graphics.*;import android.graphics.drawable.GradientDrawable;import android.os.*;import android.media.MediaPlayer;import android.net.Uri;import android.speech.*;import android.view.*;import android.webkit.*;import android.widget.*;
import com.pedro.encoder.input.gl.render.filters.object.ImageObjectFilterRender;
import com.pedro.library.multiple.MultiCamera2;import com.pedro.library.multiple.MultiType;import com.pedro.common.ConnectChecker;import com.pedro.library.view.OpenGlView;
import org.json.*;
import java.io.*;import java.net.*;import java.util.*;
public class MainActivity extends Activity implements ConnectChecker{
 SharedPreferences p;EdgeVoice voice;Bitmap avatarBmp;WebView web;OpenGlView gl;MultiCamera2 cam;LinearLayout chatBox,home,profile;ScrollView scroll;TextView[] navs=new TextView[5];TextView viewerStatus,liveBadge,categoryLabel;EditText titleEt,chatInput;Button followBtn;String category="Ngobrol";FrameLayout root;TextView status,museStatus;Button liveBtn;boolean streaming=false,front=true;MediaPlayer music;float musicVol=0.35f;Button musicBtn;
 String[] names={"YouTube","TikTok","Facebook"};String[] defs={"rtmp://a.rtmp.youtube.com/live2/","","rtmps://live-api-s.facebook.com:443/rtmp/"};boolean[] active={true,true,true};TextView[] badges=new TextView[3];HashSet<String> seen=new HashSet<>();Handler h=new Handler(Looper.getMainLooper());
 int dp(int v){return (int)(v*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int c,int r,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 TextView tv(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 void toast(String m){Toast.makeText(this,m,Toast.LENGTH_SHORT).show();if(status!=null)status.setText(m);}
 LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
 LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 void add(View parent,View v,int w,int hh){((ViewGroup)parent).addView(v,new LinearLayout.LayoutParams(w,hh));}
 protected void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("live_muse",MODE_PRIVATE);voice=new EdgeVoice(this);try{byte[] ab=android.util.Base64.decode(AvatarData.JPG,0);avatarBmp=BitmapFactory.decodeByteArray(ab,0,ab.length);}catch(Exception e){}
  root=new FrameLayout(this);root.setBackgroundColor(Color.BLACK);setContentView(root);
  LinearLayout main=col();root.addView(main,new FrameLayout.LayoutParams(-1,-1));
  scroll=new ScrollView(this);ScrollView sv=scroll;home=col();home.setPadding(dp(16),dp(10),dp(16),dp(24));sv.addView(home);
  LinearLayout head=row();ImageView logo=new ImageView(this);logo.setImageBitmap(avatarBmp);logo.setScaleType(ImageView.ScaleType.CENTER_CROP);add(head,logo,dp(52),dp(52));
  LinearLayout title=col();title.addView(tv("Live Muse",27,Color.WHITE,true));title.addView(tv("Ngobrol & Live Bareng AI",12,Color.LTGRAY,false));add(head,title,0,-2);((LinearLayout.LayoutParams)title.getLayoutParams()).weight=1;
  LinearLayout acct=col();acct.setPadding(dp(12),dp(7),dp(12),dp(7));acct.setBackground(bg(Color.rgb(25,5,8),22,Color.rgb(180,0,25)));acct.addView(tv("Muse AI",16,Color.WHITE,true));museStatus=tv(p.getBoolean("muse_logged",false)?"● Sudah Masuk":"● Masuk Muse",12,Color.rgb(80,255,140),false);acct.addView(museStatus);acct.setClickable(true);acct.setOnClickListener(v->{toast("Membuka Muse AI…");showMuse();});add(head,acct,-2,-2);head.setPadding(dp(16),dp(12),dp(16),0);main.addView(head);
  FrameLayout preview=new FrameLayout(this);preview.setBackground(bg(Color.rgb(30,0,5),20,Color.rgb(220,0,35)));gl=new OpenGlView(this);preview.addView(gl,new FrameLayout.LayoutParams(-1,-1));
  liveBadge=tv("● LIVE",15,Color.WHITE,true);TextView live=liveBadge;live.setPadding(dp(12),dp(6),dp(12),dp(6));live.setBackground(bg(Color.rgb(235,0,35),10,0));FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2);lp.setMargins(dp(12),dp(12),0,0);preview.addView(live,lp);
  TextView flip=tv("⇄",24,Color.WHITE,true);flip.setGravity(Gravity.CENTER);flip.setBackground(bg(Color.argb(150,0,0,0),24,Color.GRAY));FrameLayout.LayoutParams fp=new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.RIGHT);fp.setMargins(0,dp(12),dp(12),0);preview.addView(flip,fp);flip.setClickable(true);flip.setOnClickListener(v->{front=!front;try{setupCamera();if(cam==null)throw new Exception("kamera belum siap");cam.switchCamera();toast(front?"Kamera depan":"Kamera belakang");}catch(Exception e){front=!front;toast("Ganti kamera gagal: "+e.getMessage());}});
  TextView prevLabel=tv("Pratinjau Kamera\nKamu",14,Color.WHITE,true);prevLabel.setPadding(dp(14),dp(8),dp(14),dp(8));prevLabel.setBackground(bg(Color.argb(170,0,0,0),16,Color.DKGRAY));FrameLayout.LayoutParams pl=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.LEFT);pl.setMargins(dp(12),0,0,dp(12));preview.addView(prevLabel,pl);
  LinearLayout avBox=col();avBox.setGravity(Gravity.CENTER);ImageView av=new ImageView(this);av.setImageBitmap(avatarBmp);av.setScaleType(ImageView.ScaleType.CENTER_CROP);avBox.addView(av,new LinearLayout.LayoutParams(dp(210),dp(210)));TextView avLabel=tv("Muse • Telepon Live",14,Color.WHITE,true);avLabel.setGravity(Gravity.CENTER);avLabel.setPadding(dp(12),dp(5),dp(12),dp(5));avLabel.setBackground(bg(Color.argb(200,120,0,20),12,Color.rgb(255,80,100)));avBox.addView(avLabel);
  FrameLayout.LayoutParams avp=new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER);preview.addView(avBox,avp);
  LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(250));pp.setMargins(dp(16),dp(12),dp(16),dp(6));main.addView(preview,pp);
  main.addView(sv,new LinearLayout.LayoutParams(-1,0,1));
  // --- Alur seperti Twitch: channel, judul, kategori, ikuti ---
  category=p.getString("category","Ngobrol");
  LinearLayout chan=row();ImageView cav=new ImageView(this);cav.setImageBitmap(avatarBmp);cav.setScaleType(ImageView.ScaleType.CENTER_CROP);add(chan,cav,dp(54),dp(54));
  LinearLayout cinfo=col();cinfo.setPadding(dp(10),0,dp(6),0);
  titleEt=new EditText(this);titleEt.setText(p.getString("live_title","Live Bareng Muse AI"));titleEt.setTextColor(Color.WHITE);titleEt.setTextSize(19);titleEt.setTypeface(Typeface.DEFAULT_BOLD);titleEt.setBackgroundColor(Color.TRANSPARENT);titleEt.setSingleLine(true);
  titleEt.setOnFocusChangeListener((v,has)->{if(!has){p.edit().putString("live_title",titleEt.getText().toString().trim()).apply();toast("Judul live tersimpan.");}});
  cinfo.addView(titleEt);
  categoryLabel=tv("Muse AI • "+category,13,Color.rgb(255,90,110),true);cinfo.addView(categoryLabel);
  viewerStatus=tv("○ Belum live • chat penonton masuk Muse",12,Color.LTGRAY,false);cinfo.addView(viewerStatus);
  add(chan,cinfo,0,-2);((LinearLayout.LayoutParams)cinfo.getLayoutParams()).weight=1;
  followBtn=new Button(this);boolean fol=p.getBoolean("follow_muse",false);followBtn.setText(fol?"✓ Mengikuti":"＋ Ikuti");followBtn.setTextColor(Color.WHITE);followBtn.setAllCaps(false);followBtn.setBackground(bg(fol?Color.rgb(60,60,65):Color.rgb(145,70,255),14,0));
  followBtn.setOnClickListener(v->{boolean f=!p.getBoolean("follow_muse",false);p.edit().putBoolean("follow_muse",f).apply();followBtn.setText(f?"✓ Mengikuti":"＋ Ikuti");followBtn.setBackground(bg(f?Color.rgb(60,60,65):Color.rgb(145,70,255),14,0));toast(f?"Mengikuti channel Muse.":"Berhenti mengikuti.");});
  add(chan,followBtn,dp(118),dp(48));home.addView(chan);
  home.addView(tv("Kategori",17,Color.WHITE,true));
  HorizontalScrollView hsv=new HorizontalScrollView(this);hsv.setHorizontalScrollBarEnabled(false);LinearLayout chips=row();
  String[] cats={"Ngobrol","Musik","Teknologi","Berita","Game","Masak","Olahraga"};
  for(String cname:cats){Button chip=new Button(this);chip.setText(cname);chip.setAllCaps(false);chip.setTextColor(Color.WHITE);chip.setBackground(bg(cname.equals(category)?Color.rgb(145,70,255):Color.rgb(35,35,40),20,Color.rgb(90,90,100)));
   chip.setOnClickListener(v->{category=cname;p.edit().putString("category",cname).apply();categoryLabel.setText("Muse AI • "+cname);for(int k=0;k<chips.getChildCount();k++)chips.getChildAt(k).setBackground(bg(((Button)chips.getChildAt(k)).getText().toString().equals(cname)?Color.rgb(145,70,255):Color.rgb(35,35,40),20,Color.rgb(90,90,100)));toast("Kategori: "+cname);});
   LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-2,dp(44));clp.setMargins(0,dp(8),dp(8),dp(8));chips.addView(chip,clp);}
  hsv.addView(chips);home.addView(hsv);
  home.addView(tv("🔴 Live Channels",20,Color.WHITE,true));
  String[] chanIcons={"▶ YouTube","♪ TikTok","f Facebook"};
  for(int i=0;i<3;i++){final int idx=i;LinearLayout r=row();r.setPadding(dp(12),dp(10),dp(12),dp(10));r.setBackground(bg(Color.rgb(22,22,26),14,Color.rgb(70,70,80)));
   LinearLayout ci=col();ci.addView(tv(chanIcons[i],17,Color.WHITE,true));ci.addView(tv("Muse AI • "+category+" • ketuk untuk kunci live",12,Color.LTGRAY,false));add(r,ci,0,-2);((LinearLayout.LayoutParams)ci.getLayoutParams()).weight=1;
   r.addView(tv(hasKey(i)?"🔑 Siap":"Pasang kunci ›",13,Color.rgb(255,90,110),true));
   r.setClickable(true);r.setOnClickListener(v->settings(idx));
   LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(-1,-2);rlp.setMargins(0,dp(6),0,dp(2));home.addView(r,rlp);}
  LinearLayout ph=row();TextView pt=tv("Pilih Platform Live",21,Color.WHITE,true);add(ph,pt,0,-2);((LinearLayout.LayoutParams)pt.getLayoutParams()).weight=1;ph.addView(tv("Aktifkan untuk siaran",12,Color.LTGRAY,false));home.addView(ph);
  LinearLayout plats=row();String[] icons={"▶","♪","f"};int[] cols={Color.RED,Color.WHITE,Color.rgb(20,110,255)};
  for(int i=0;i<3;i++){final int idx=i;LinearLayout c=col();c.setGravity(Gravity.CENTER);c.setPadding(dp(8),dp(16),dp(8),dp(14));c.setBackground(bg(Color.rgb(28,3,7),18,Color.rgb(230,0,40)));
   TextView ic=tv(icons[i],42,cols[i],true);ic.setGravity(Gravity.CENTER);c.addView(ic);TextView nm=tv(names[i],18,Color.WHITE,true);nm.setGravity(Gravity.CENTER);c.addView(nm);
   badges[i]=tv(hasKey(i)?"🔑 Kunci siap":"Belum ada kunci",12,Color.WHITE,true);badges[i].setGravity(Gravity.CENTER);badges[i].setPadding(dp(14),dp(5),dp(14),dp(5));badges[i].setBackground(bg(Color.rgb(150,0,25),14,0));c.addView(badges[i]);
   Button atur=new Button(this);atur.setText("🔑 Atur Kunci");atur.setTextColor(Color.WHITE);atur.setTextSize(14);atur.setAllCaps(false);atur.setBackground(bg(Color.rgb(45,0,10),14,Color.rgb(255,80,100)));atur.setOnClickListener(v->settings(idx));LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(52));ap.setMargins(0,dp(10),0,0);c.addView(atur,ap);
   c.setClickable(true);c.setOnClickListener(v->{active[idx]=!active[idx];badges[idx].setText(!active[idx]?"Nonaktif":hasKey(idx)?"🔑 Kunci siap":"Belum ada kunci");toast(names[idx]+(active[idx]?" aktif":" nonaktif"));});
   c.setOnLongClickListener(v->{settings(idx);return true;});
   LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);cp.setMargins(i==0?0:dp(5),dp(10),i==2?0:dp(5),dp(16));plats.addView(c,cp);}
  home.addView(plats);
  home.addView(tv("● Chat Penonton",20,Color.WHITE,true));
  chatBox=col();home.addView(chatBox);
  addChat("Muse AI","Halo! Chat penonton akan masuk ke sini, lalu aku jawab tulisan dan suara.");
  LinearLayout chatRow=row();chatInput=new EditText(this);chatInput.setHint("Kirim pesan chat…");chatInput.setTextColor(Color.WHITE);chatInput.setHintTextColor(Color.GRAY);chatInput.setBackground(bg(Color.rgb(30,30,35),14,Color.rgb(90,90,100)));chatInput.setPadding(dp(12),dp(8),dp(12),dp(8));
  add(chatRow,chatInput,0,dp(52));((LinearLayout.LayoutParams)chatInput.getLayoutParams()).weight=1;
  Button sendChat=new Button(this);sendChat.setText("Kirim");sendChat.setTextColor(Color.WHITE);sendChat.setAllCaps(false);sendChat.setBackground(bg(Color.rgb(145,70,255),14,0));
  sendChat.setOnClickListener(v->{String m=chatInput.getText().toString().trim();if(m.isEmpty()){toast("Tulis pesan dulu.");return;}chatInput.setText("");askMuse("Mas Irwan",m);});
  LinearLayout.LayoutParams sclp=new LinearLayout.LayoutParams(dp(86),dp(52));sclp.setMargins(dp(8),0,0,0);chatRow.addView(sendChat,sclp);
  LinearLayout.LayoutParams crlp=new LinearLayout.LayoutParams(-1,dp(56));crlp.setMargins(0,dp(8),0,dp(4));home.addView(chatRow,crlp);
  Button phone=new Button(this);phone.setText("☎  Telepon Muse Langsung Live\nVideo Muse tampil, suara langsung");phone.setTextColor(Color.WHITE);phone.setTextSize(18);phone.setAllCaps(false);phone.setBackground(bg(Color.rgb(22,3,7),18,Color.rgb(200,0,35)));phone.setOnClickListener(v->callMuse());phone.setOnLongClickListener(v->{String[] opts={"15 detik","20 detik","25 detik","30 detik"};int[] vals={15,20,25,30};new AlertDialog.Builder(this).setTitle("Omongan otomatis Muse").setItems(opts,(d,w)->{p.edit().putInt("auto_seconds",vals[w]).apply();toast("Sapaan otomatis tiap "+vals[w]+" detik bila sepi.");}).show();return true;});
  LinearLayout.LayoutParams php=new LinearLayout.LayoutParams(-1,dp(82));php.setMargins(0,dp(16),0,dp(12));home.addView(phone,php);
  LinearLayout musicRow=row();musicBtn=new Button(this);musicBtn.setText("♪ Musik MP3");musicBtn.setTextColor(Color.WHITE);musicBtn.setAllCaps(false);musicBtn.setBackground(bg(Color.rgb(28,3,7),16,Color.rgb(220,0,40)));
  musicBtn.setOnClickListener(v->{if(music!=null&&music.isPlaying()){music.pause();musicBtn.setText("▶ Musik MP3");toast("Musik dijeda");}else if(music!=null){music.start();musicBtn.setText("❚❚ Musik MP3");toast("Musik jalan");}else{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,9);}});
  musicBtn.setOnLongClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("audio/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,9);return true;});
  add(musicRow,musicBtn,dp(150),dp(58));TextView volLabel=tv(" Volume",13,Color.WHITE,true);musicRow.addView(volLabel);
  SeekBar vol=new SeekBar(this);vol.setMax(100);vol.setProgress(35);vol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int pr,boolean u){musicVol=pr/100f;if(music!=null)music.setVolume(musicVol,musicVol);}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
  add(musicRow,vol,0,dp(58));((LinearLayout.LayoutParams)vol.getLayoutParams()).weight=1;
  LinearLayout.LayoutParams mrp=new LinearLayout.LayoutParams(-1,dp(62));mrp.setMargins(0,0,0,dp(12));home.addView(musicRow,mrp);
  home.addView(tv("Akun Tersimpan",20,Color.WHITE,true));
  LinearLayout accts=row();String[] acctNames={"Muse AI","YouTube","TikTok","Facebook"};String[] acctUrls={"https://muse.ai/","https://www.youtube.com/","https://www.tiktok.com/","https://www.facebook.com/"};
  for(int i=0;i<4;i++){final int idx=i;LinearLayout c=col();c.setGravity(Gravity.CENTER);c.setPadding(dp(4),dp(12),dp(4),dp(12));c.setBackground(bg(Color.rgb(28,3,7),16,Color.rgb(230,0,40)));
   if(idx==0){ImageView iv=new ImageView(this);iv.setImageBitmap(avatarBmp);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);c.addView(iv,new LinearLayout.LayoutParams(dp(44),dp(44)));}
   else c.addView(tv(new String[]{"","▶","♪","f"}[idx],30,Color.WHITE,true));
   TextView nm=tv(p.getString("acct_name"+idx,acctNames[idx]),13,Color.WHITE,true);nm.setGravity(Gravity.CENTER);c.addView(nm);
   c.addView(tv("Sesi tersimpan",10,Color.rgb(80,255,140),false));
   c.setClickable(true);c.setOnClickListener(v->showSite(acctNames[idx],acctUrls[idx]));
   c.setOnLongClickListener(v->{EditText et=new EditText(this);et.setText(p.getString("acct_name"+idx,acctNames[idx]));
    new AlertDialog.Builder(this).setTitle(acctNames[idx]).setView(et).setPositiveButton("Edit Nama",(d,w)->{p.edit().putString("acct_name"+idx,et.getText().toString().trim()).apply();nm.setText(et.getText().toString().trim());toast("Nama akun diganti.");}).setNeutralButton("Hapus Sesi",(d,w)->{android.webkit.CookieManager.getInstance().removeAllCookies(null);toast("Sesi dihapus, login lagi.");}).setNegativeButton("Batal",null).show();return true;});
   LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);cp.setMargins(i==0?0:dp(4),dp(10),i==3?0:dp(4),dp(14));accts.addView(c,cp);}
  home.addView(accts);
  LinearLayout feat=row();
  Button massal=new Button(this);massal.setText("💬 Chat Massal");massal.setTextColor(Color.WHITE);massal.setAllCaps(false);massal.setBackground(bg(Color.rgb(28,3,7),16,Color.rgb(220,0,40)));
  massal.setOnClickListener(v->{EditText et=new EditText(this);et.setHint("Tulis pesan untuk Muse + semua live");
   new AlertDialog.Builder(this).setTitle("Chat Massal").setView(et).setPositiveButton("Kirim Semua",(d,w)->{String m=et.getText().toString().trim();if(!m.isEmpty())askMuse("Mas Irwan (massal)",m);}).setNegativeButton("Batal",null).show();});
  add(feat,massal,0,dp(54));((LinearLayout.LayoutParams)massal.getLayoutParams()).weight=1;
  Button tema=new Button(this);tema.setText("🎨 Tema");tema.setTextColor(Color.WHITE);tema.setAllCaps(false);tema.setBackground(bg(Color.rgb(28,3,7),16,Color.rgb(220,0,40)));
  tema.setOnClickListener(v->{int t=(p.getInt("tema",0)+1)%3;p.edit().putInt("tema",t).apply();applyTema(t);toast("Tema diganti.");});
  LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,dp(54),1);tp.setMargins(dp(8),0,0,0);feat.addView(tema,tp);
  LinearLayout.LayoutParams frp=new LinearLayout.LayoutParams(-1,dp(58));frp.setMargins(0,0,0,dp(12));home.addView(feat,frp);
  Button keyBtn=new Button(this);keyBtn.setText("🔑  Pasang Kunci Live\nYouTube • TikTok • Facebook");keyBtn.setTextColor(Color.WHITE);keyBtn.setTextSize(19);keyBtn.setAllCaps(false);keyBtn.setBackground(bg(Color.rgb(45,0,10),18,Color.rgb(255,80,100)));keyBtn.setOnClickListener(v->chooseKey());
  LinearLayout.LayoutParams kbp=new LinearLayout.LayoutParams(-1,dp(76));kbp.setMargins(0,0,0,dp(12));home.addView(keyBtn,kbp);
  liveBtn=new Button(this);liveBtn.setText("◉  Mulai Live\nMulai siaran sekarang");liveBtn.setTextColor(Color.WHITE);liveBtn.setTextSize(24);liveBtn.setAllCaps(false);liveBtn.setBackground(bg(Color.rgb(235,0,35),20,Color.rgb(255,80,100)));liveBtn.setOnClickListener(v->toggleLive());
  home.addView(liveBtn,new LinearLayout.LayoutParams(-1,dp(92)));
  status=tv("Tombol 🔑 Pasang Kunci Live untuk isi kunci.  Sapaan otomatis penonton tiap 15–30 detik bila sepi. Sesi Muse tersimpan.",12,Color.LTGRAY,false);status.setPadding(0,dp(12),0,0);home.addView(status);
  LinearLayout bottom=row();bottom.setBackgroundColor(Color.rgb(8,0,2));String[] nav={"⌂\nBeranda","🧭\nJelajah","◉\nLive","☎\nTelepon","◎\nProfil"};
  for(int i=0;i<5;i++){final int idx=i;TextView n=tv(nav[i],12,i==0?Color.rgb(255,45,65):Color.LTGRAY,true);navs[i]=n;n.setGravity(Gravity.CENTER);n.setClickable(true);n.setBackground(idx==2?bg(Color.rgb(235,0,35),16,0):bg(Color.TRANSPARENT,0,0));if(idx==2)n.setTextColor(Color.WHITE);n.setOnClickListener(v->{for(int j=0;j<5;j++)if(j!=2)navs[j].setTextColor(j==idx?Color.rgb(255,45,65):Color.LTGRAY);if(idx==0){scroll.smoothScrollTo(0,0);toast("Beranda");}else if(idx==1){scroll.smoothScrollTo(0,dp(120));toast("Jelajah kategori dan Live Channels");}else if(idx==3)callMuse();else if(idx==4)showMuse();else if(idx==2)toggleLive();});bottom.addView(n,new LinearLayout.LayoutParams(0,dp(72),1));}
  main.addView(bottom,new LinearLayout.LayoutParams(-1,dp(72)));
  try{pollChats();}catch(Exception e){} try{autoTalk();}catch(Exception e){}
  gl.getHolder().addCallback(new SurfaceHolder.Callback(){public void surfaceCreated(SurfaceHolder holder){h.postDelayed(()->startPreview(),400);}public void surfaceChanged(SurfaceHolder holder,int f,int w,int hh){}public void surfaceDestroyed(SurfaceHolder holder){}});
 }
 long lastTalk=System.currentTimeMillis();int talkIdx=0;
 void autoTalk(){h.postDelayed(new Runnable(){public void run(){
  int jeda=Math.max(15,Math.min(30,p.getInt("auto_seconds",20)));
  if(streaming&&System.currentTimeMillis()-lastTalk>=jeda*1000L){String[] sapa={
   "Halo penonton! Selamat datang di live Muse. Yang baru masuk, tulis halo di chat ya, nanti langsung aku balas.",
   "Halo semuanya! Jangan cuma nonton, ayo komentar. Tanya apa saja, Muse siap menjawab dengan suara.",
   "Selamat datang yang baru bergabung! Absen dulu di chat, dari kota mana saja nih?",
   "Halo halo! Live masih jalan bareng Muse. Kirim pertanyaan kalian, biar obrolannya makin seru.",
   "Terima kasih sudah mampir! Klik suka dan tulis komentar ya, aku bacakan dan jawab langsung.",
   "Halo penonton setia! Mau bahas apa malam ini? Tulis di chat, jangan malu-malu."};
   String kata=sapa[talkIdx++%sapa.length];addChat("Muse AI",kata);speak(kata);lastTalk=System.currentTimeMillis();}
  h.postDelayed(this,1000);}},1000);}
 void setupCamera(){if(cam!=null)return;try{ConnectChecker[] checks=new ConnectChecker[3];for(int i=0;i<3;i++){final int idx=i;checks[i]=new ConnectChecker(){
  public void onConnectionStarted(String u){runOnUiThread(()->status.setText(names[idx]+" menyambung…"));}
  public void onConnectionSuccess(){runOnUiThread(()->{status.setText(names[idx]+" LIVE");badges[idx].setText("● LIVE");});}
  public void onConnectionFailed(String r){runOnUiThread(()->status.setText(names[idx]+" gagal: "+r));}
  public void onNewBitrate(long b){}
  public void onDisconnect(){runOnUiThread(()->badges[idx].setText(!active[idx]?"Nonaktif":hasKey(idx)?"🔑 Kunci siap":"Belum ada kunci"));}
  public void onAuthError(){runOnUiThread(()->status.setText(names[idx]+" kunci live ditolak"));}
  public void onAuthSuccess(){}};}
  cam=new MultiCamera2(gl,checks,new ConnectChecker[0],new ConnectChecker[0],new ConnectChecker[0]);
  }catch(Throwable e){cam=null;if(status!=null)status.setText("Kamera belum siap: "+e.getMessage());}
 }
 void applyAvatarFilter(){try{if(cam==null||avatarBmp==null)return;ImageObjectFilterRender f=new ImageObjectFilterRender();f.setImage(avatarBmp);f.setScale(72,42);f.setPosition(com.pedro.encoder.utils.gl.TranslateTo.CENTER);cam.getGlInterface().setFilter(f);}catch(Throwable e){}
 }
 void startPreview(){try{if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)return;setupCamera();if(cam==null)return;if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED&&!cam.isOnPreview())cam.startPreview(front?com.pedro.encoder.input.video.CameraHelper.Facing.FRONT:com.pedro.encoder.input.video.CameraHelper.Facing.BACK);}catch(Exception e){status.setText("Kamera: "+e.getMessage());}}
 void toggleLive(){if(streaming){try{for(int i=0;i<3;i++)cam.stopStream(MultiType.RTMP,i);}catch(Exception e){}streaming=false;liveBtn.setText("◉  Mulai Live\nMulai siaran sekarang");status.setText("Live berhenti.");if(viewerStatus!=null)viewerStatus.setText("○ Belum live • chat penonton masuk Muse");return;}
  if(checkSelfPermission(Manifest.permission.CAMERA)!=0||checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=0){requestPermissions(new String[]{Manifest.permission.CAMERA,Manifest.permission.RECORD_AUDIO},1);return;}
  boolean any=false;for(int i=0;i<3;i++)if(active[i]&&hasKey(i))any=true;
  if(!any){toast("Pasang kunci live dulu.");chooseKey();return;}
  setupCamera();if(cam==null){status.setText("Kamera HP belum siap, coba lagi.");return;}
  if(gl.getSurfaceTexture()==null){startPreview();status.setText("Menyiapkan kamera…");h.postDelayed(()->{if(!streaming)toggleLive();},900);return;}
  if(!cam.isOnPreview())startPreview();
  try{boolean ok=cam.prepareVideo(720,1280,30,2500*1024,0,0)&&cam.prepareAudio(128*1024,44100,true,true,true);
   if(!ok){status.setText("Encoder HP tidak siap.");return;}
   applyAvatarFilter();
   StringBuilder tujuan=new StringBuilder();int jumlah=0;
   for(int i=0;i<3;i++){String u=p.getString("url"+i,"").trim();if(active[i]&&hasKey(i)){cam.startStream(MultiType.RTMP,i,u);if(jumlah++>0)tujuan.append(" + ");tujuan.append(names[i]);}}
   streaming=true;if(viewerStatus!=null)viewerStatus.setText("🔴 LIVE • "+(titleEt!=null?titleEt.getText().toString():"Live Muse")+" • "+category);liveBtn.setText("■  Berhenti Live\nSiaran sedang berjalan");status.setText("LIVE bersamaan ke "+jumlah+" platform: "+tujuan+". Gambar Muse besar di depan siaran.");addChat("Muse AI","Live dimulai bersamaan ke "+tujuan+". Gambar teleponku tampil besar di depan siaran.");
  }catch(Exception e){status.setText("Live gagal: "+e.getMessage());}
 }
 boolean hasKey(int i){String u=p.getString("url"+i,"").trim();return u.length()>defs[i].length()&&!u.endsWith("/");}
 void chooseKey(){new AlertDialog.Builder(this).setTitle("Pasang Kunci Live").setItems(new String[]{"▶ YouTube","♪ TikTok","f Facebook"},(d,w)->settings(w)).show();}
 void settings(int idx){LinearLayout box=col();box.setPadding(dp(20),dp(10),dp(20),0);
  String cur=p.getString("url"+idx,defs[idx]);String server=defs[idx],key="";
  if(cur.length()>defs[idx].length()&&cur.startsWith(defs[idx]))key=cur.substring(defs[idx].length());
  else if(!cur.isEmpty()&&!cur.equals(defs[idx])){int sl=cur.lastIndexOf('/');if(sl>8){server=cur.substring(0,sl+1);key=cur.substring(sl+1);}}
  box.addView(tv("1. Server RTMP",13,Color.DKGRAY,true));
  EditText url=new EditText(this);url.setHint(idx==1?"rtmp://server-tiktok/live/":"Server RTMP");url.setText(server);url.setSingleLine(false);box.addView(url);
  box.addView(tv("2. Kunci Live (tempel di sini)",13,Color.DKGRAY,true));
  EditText keyEt=new EditText(this);keyEt.setHint("Tempel kunci live "+names[idx]);keyEt.setText(key);keyEt.setSingleLine(false);box.addView(keyEt);
  box.addView(tv("3. Chat penonton (boleh kosong)",13,Color.DKGRAY,true));
  EditText chat=new EditText(this);chat.setHint(idx==0?"YouTube: liveChatId|APIkey":idx==2?"Facebook: liveVideoId|token":"TikTok: username");chat.setText(p.getString("chat"+idx,""));box.addView(chat);
  new AlertDialog.Builder(this).setTitle("🔑 Kunci Live "+names[idx]).setMessage("Kunci disimpan hanya di HP ini.").setView(box).setPositiveButton("Simpan Kunci",(d,w)->{String sv2=url.getText().toString().trim();String k=keyEt.getText().toString().trim();if(k.isEmpty()){toast("Kunci live masih kosong.");return;}if(!sv2.endsWith("/"))sv2+="/";p.edit().putString("url"+idx,sv2+k).putString("chat"+idx,chat.getText().toString().trim()).apply();active[idx]=true;badges[idx].setText("🔑 Kunci siap");toast(names[idx]+" tersimpan, kunci live siap.");}).setNegativeButton("Batal",null).show();
 }
 void setupWeb(){if(web!=null)return;try{web=new WebView(this);}catch(Throwable e){web=null;toast("WebView HP tidak tersedia.");return;}WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setDatabaseEnabled(true);s.setMediaPlaybackRequiresUserGesture(false);
  android.webkit.CookieManager cm=android.webkit.CookieManager.getInstance();cm.setAcceptCookie(true);cm.setAcceptThirdPartyCookies(web,true);
  web.addJavascriptInterface(new Object(){@JavascriptInterface public void answer(String text){if(text!=null&&text.trim().length()>2){runOnUiThread(()->{addChat("Muse AI",text.trim());speak(text.trim());});}}
   @JavascriptInterface public void loggedIn(){p.edit().putBoolean("muse_logged",true).apply();runOnUiThread(()->museStatus.setText("● Sudah Masuk"));}}, "LiveMuse");
  web.setWebViewClient(new WebViewClient(){public void onPageFinished(WebView v,String u){android.webkit.CookieManager.getInstance().flush();v.evaluateJavascript("if(!/sign in|log in|masuk/i.test(document.body.innerText.slice(0,500)))LiveMuse.loggedIn();(function(){if(window.__lm)return;window.__lm=1;let last='';setInterval(()=>{let els=[...document.querySelectorAll('[data-testid*=message],.prose,article')];let t=els.length?els[els.length-1].innerText:'';if(t&&t!==last&&t.length>10){last=t;LiveMuse.answer(t);}},2500);})()",null);}});
  web.setWebChromeClient(new WebChromeClient(){public void onPermissionRequest(PermissionRequest r){r.grant(r.getResources());}});
  web.loadUrl("https://muse.ai/");
 }
 void applyTema(int t){int[] cols={Color.rgb(235,0,35),Color.rgb(0,150,150),Color.rgb(120,60,220)};if(liveBtn!=null)liveBtn.setBackground(bg(cols[t],20,Color.WHITE));root.setBackgroundColor(t==0?Color.BLACK:t==1?Color.rgb(0,25,25):Color.rgb(18,8,35));}
 void showSite(String title,String url){setupWeb();if(web==null)return;web.loadUrl(url);showMusePage(title);}
 void showMuse(){setupWeb();if(web==null)return;web.loadUrl("https://muse.ai/");showMusePage("Muse AI — sesi tersimpan");startVoiceCall();}
 void startVoiceCall(){status.setText("Menyambungkan telepon Muse…");
  String js="(function(){let n=0;let iv=setInterval(()=>{n++;let b=[...document.querySelectorAll('button')].find(x=>/voice|call|telepon|suara/i.test((x.getAttribute('aria-label')||'')+' '+(x.title||'')));if(b){b.click();clearInterval(iv);}if(n>20)clearInterval(iv);},1000);})()";
  h.postDelayed(()->{if(web!=null)try{web.evaluateJavascript(js,null);}catch(Exception e){}},1500);}
 void showMusePage(String title){if(web.getParent()!=null)((ViewGroup)web.getParent()).removeView(web);
  FrameLayout page=new FrameLayout(this);page.setBackgroundColor(Color.BLACK);LinearLayout top=row();Button back=new Button(this);back.setText("‹ Kembali");back.setOnClickListener(v->root.removeView(page));top.addView(back);ImageView hav=new ImageView(this);hav.setImageBitmap(avatarBmp);hav.setScaleType(ImageView.ScaleType.CENTER_CROP);top.addView(hav,new LinearLayout.LayoutParams(dp(40),dp(40)));top.addView(tv("  "+title,17,Color.WHITE,true));
  LinearLayout wrap=col();wrap.addView(top);wrap.addView(web,new LinearLayout.LayoutParams(-1,0,1));page.addView(wrap);root.addView(page,new FrameLayout.LayoutParams(-1,-1));
 }
 void askMuse(String who,String msg){addChat(who,msg);String prompt="Live kategori "+category+", judul "+(titleEt!=null?titleEt.getText().toString():"Live Muse")+". Penonton live "+who+" bertanya: "+msg+" Jawab singkat ramah Bahasa Indonesia untuk dibacakan saat live.";
  String js="(function(){let e=document.querySelector('textarea,[contenteditable=true]');if(!e)return;e.focus();document.execCommand('insertText',false,"+JSONObject.quote(prompt)+");e.dispatchEvent(new InputEvent('input',{bubbles:true}));setTimeout(()=>{let b=[...document.querySelectorAll('button')].find(x=>/send|kirim/i.test(x.getAttribute('aria-label')||x.innerText));if(b)b.click();else e.dispatchEvent(new KeyboardEvent('keydown',{key:'Enter',bubbles:true}));},500);})()";
  setupWeb();if(web!=null)try{web.evaluateJavascript(js,null);}catch(Exception e){}
 }
 void addChat(String who,String msg){lastTalk=System.currentTimeMillis();LinearLayout bubble=col();bubble.setPadding(dp(14),dp(10),dp(14),dp(10));boolean muse=who.contains("Muse");
  bubble.setBackground(bg(muse?Color.rgb(45,0,10):Color.rgb(28,28,30),18,muse?Color.rgb(230,0,40):Color.DKGRAY));
  bubble.addView(tv(who,14,muse?Color.rgb(255,80,100):Color.WHITE,true));bubble.addView(tv(msg,16,Color.WHITE,false));
  if(muse){TextView sp=tv("🔊 Dengarkan Suara  ▶",14,Color.WHITE,true);sp.setOnClickListener(v->speak(msg));bubble.addView(sp);}
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(muse?dp(55):dp(35),dp(6),muse?0:dp(35),dp(6));chatBox.addView(bubble,lp);
  while(chatBox.getChildCount()>30)chatBox.removeViewAt(0);
 }
 void speak(String t){voice.speak(t,ok->{if(!ok)runOnUiThread(()->status.setText("Suara Muse gagal, cek internet HP."));});}
 void callMuse(){if(!streaming){boolean any=false;for(int i=0;i<3;i++)if(active[i]&&hasKey(i))any=true;if(any)toggleLive();}
  toast("Telepon Muse langsung live.");showMuse();}
 protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req==9&&res==RESULT_OK&&data!=null&&data.getData()!=null){try{Uri u=data.getData();getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);if(music!=null)music.release();music=MediaPlayer.create(this,u);music.setLooping(true);music.setVolume(musicVol,musicVol);music.start();musicBtn.setText("❚❚ Musik MP3");status.setText("Musik latar jalan, Muse tetap jawab chat.");}catch(Exception e){status.setText("Musik gagal: "+e.getMessage());}}else if(req==7&&res==RESULT_OK&&data!=null){ArrayList<String> r=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);if(r!=null&&!r.isEmpty())askMuse("Mas Irwan",r.get(0));}}
 void pollChats(){h.postDelayed(new Runnable(){public void run(){new Thread(()->{pollYouTube();pollFacebook();}).start();h.postDelayed(this,8000);}},3000);}
 String get(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();c.setConnectTimeout(6000);c.setReadTimeout(6000);BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream()));StringBuilder sb=new StringBuilder();String l;while((l=r.readLine())!=null)sb.append(l);return sb.toString();}
 void pollYouTube(){try{String cfg=p.getString("chat0","");if(!cfg.contains("|"))return;String[] a=cfg.split("\\|",2);
  JSONObject j=new JSONObject(get("https://www.googleapis.com/youtube/v3/liveChat/messages?part=snippet,authorDetails&liveChatId="+URLEncoder.encode(a[0],"UTF-8")+"&key="+URLEncoder.encode(a[1],"UTF-8")));
  JSONArray items=j.optJSONArray("items");if(items==null)return;for(int i=0;i<items.length();i++){JSONObject it=items.getJSONObject(i);String id=it.optString("id");if(seen.add("yt"+id)){String who=it.getJSONObject("authorDetails").optString("displayName","Penonton");String msg=it.getJSONObject("snippet").optString("displayMessage","");if(!msg.isEmpty())runOnUiThread(()->askMuse(who+" (YouTube)",msg));}}}catch(Exception e){}}
 void pollFacebook(){try{String cfg=p.getString("chat2","");if(!cfg.contains("|"))return;String[] a=cfg.split("\\|",2);
  JSONObject j=new JSONObject(get("https://graph.facebook.com/v21.0/"+a[0]+"/comments?order=reverse_chronological&access_token="+URLEncoder.encode(a[1],"UTF-8")));
  JSONArray items=j.optJSONArray("data");if(items==null)return;for(int i=Math.min(items.length(),10)-1;i>=0;i--){JSONObject it=items.getJSONObject(i);String id=it.optString("id");if(seen.add("fb"+id)){String who=it.optJSONObject("from")!=null?it.getJSONObject("from").optString("name","Penonton"):"Penonton";String msg=it.optString("message","");if(!msg.isEmpty())runOnUiThread(()->askMuse(who+" (Facebook)",msg));}}}catch(Exception e){}}
 public void onRequestPermissionsResult(int req,String[] perms,int[] res){super.onRequestPermissionsResult(req,perms,res);boolean ok=true;for(int r:res)if(r!=PackageManager.PERMISSION_GRANTED)ok=false;toast(ok?"Izin kamera dan mikrofon aktif.":"Izin belum lengkap, tombol Live akan meminta lagi.");if(ok)h.postDelayed(this::startPreview,400);}
 protected void onResume(){super.onResume();h.postDelayed(this::startPreview,500);}
 protected void onPause(){android.webkit.CookieManager.getInstance().flush();super.onPause();}
 protected void onDestroy(){android.webkit.CookieManager.getInstance().flush();try{if(cam!=null){if(streaming)for(int i=0;i<3;i++)cam.stopStream(MultiType.RTMP,i);cam.stopPreview();}}catch(Throwable e){}if(music!=null)music.release();super.onDestroy();}
 public void onConnectionStarted(String u){}public void onConnectionSuccess(){}public void onConnectionFailed(String r){}public void onNewBitrate(long b){}public void onDisconnect(){}public void onAuthError(){}public void onAuthSuccess(){}
}

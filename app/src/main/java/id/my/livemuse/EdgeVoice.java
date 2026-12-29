package id.my.livemuse;
import android.content.Context;import android.media.MediaPlayer;
import java.io.*;import java.net.Socket;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.security.SecureRandom;
import java.util.*;import java.util.concurrent.*;
import javax.net.ssl.SSLSocketFactory;
// Suara neural perempuan Indonesia (bukan Google TTS), mirip suara telepon Muse.
class EdgeVoice{
 interface Cb{void done(boolean ok);}
 static final String TOKEN="6A5AA1D4EAFF4E9FB37E23D68491D6F4";
 final Context ctx;final ExecutorService ex=Executors.newSingleThreadExecutor();MediaPlayer player;
 EdgeVoice(Context c){ctx=c;}
 void speak(String text,Cb cb){ex.execute(()->{boolean ok=false;try{byte[] mp3=synth(text);if(mp3.length>1000){play(mp3);ok=true;}}catch(Exception e){}if(cb!=null)cb.done(ok);});}
 void play(byte[] mp3)throws Exception{File f=new File(ctx.getCacheDir(),"muse-voice.mp3");try(FileOutputStream o=new FileOutputStream(f)){o.write(mp3);}
  CountDownLatch latch=new CountDownLatch(1);
  android.os.Handler h=new android.os.Handler(android.os.Looper.getMainLooper());
  h.post(()->{try{if(player!=null)player.release();player=new MediaPlayer();player.setDataSource(f.getAbsolutePath());player.setOnCompletionListener(m->latch.countDown());player.setOnErrorListener((m,a,b)->{latch.countDown();return true;});player.prepare();player.start();}catch(Exception e){latch.countDown();}});
  latch.await(120,TimeUnit.SECONDS);}
 static String gec()throws Exception{long ticks=(System.currentTimeMillis()/1000+11644473600L)*10000000L;ticks-=ticks%3000000000L;
  MessageDigest md=MessageDigest.getInstance("SHA-256");byte[] d=md.digest((ticks+TOKEN).getBytes(StandardCharsets.US_ASCII));
  StringBuilder sb=new StringBuilder();for(byte b:d)sb.append(String.format("%02X",b));return sb.toString();}
 byte[] synth(String text)throws Exception{
  String path="/consumer/speech/synthesize/readaloud/edge/v1?TrustedClientToken="+TOKEN+"&Sec-MS-GEC="+gec()+"&Sec-MS-GEC-Version=1-130.0.2849.68";
  Socket s=SSLSocketFactory.getDefault().createSocket("speech.platform.bing.com",443);s.setSoTimeout(30000);
  InputStream in=s.getInputStream();OutputStream out=s.getOutputStream();
  String key=Base64.getEncoder().encodeToString(new byte[16]);new SecureRandom().nextBytes(new byte[16]);
  byte[] kb=new byte[16];new SecureRandom().nextBytes(kb);key=Base64.getEncoder().encodeToString(kb);
  String req="GET "+path+" HTTP/1.1\r\nHost: speech.platform.bing.com\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: "+key+"\r\nSec-WebSocket-Version: 13\r\nOrigin: chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold\r\nUser-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36 Edg/130.0.0.0\r\n\r\n";
  out.write(req.getBytes(StandardCharsets.US_ASCII));out.flush();
  StringBuilder head=new StringBuilder();int c;while(!head.toString().endsWith("\r\n\r\n")&&(c=in.read())!=-1)head.append((char)c);
  if(!head.toString().contains("101")){s.close();throw new IOException("voice handshake");}
  String ts=new java.text.SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss 'GMT'Z (z)",Locale.US).format(new Date());
  send(out,1,("X-Timestamp:"+ts+"\r\nContent-Type:application/json; charset=utf-8\r\nPath:speech.config\r\n\r\n{\"context\":{\"synthesis\":{\"audio\":{\"metadataoptions\":{\"sentenceBoundaryEnabled\":\"false\",\"wordBoundaryEnabled\":\"false\"},\"outputFormat\":\"audio-24khz-48kbitrate-mono-mp3\"}}}}").getBytes(StandardCharsets.UTF_8));
  String esc=text.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");
  String ssml="<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='id-ID'><voice name='id-ID-GadisNeural'><prosody pitch='+4Hz' rate='+4%' volume='+0%'>"+esc+"</prosody></voice></speak>";
  send(out,1,("X-RequestId:"+UUID.randomUUID().toString().replace("-","")+"\r\nContent-Type:application/ssml+xml\r\nX-Timestamp:"+ts+"Z\r\nPath:ssml\r\n\r\n"+ssml).getBytes(StandardCharsets.UTF_8));
  ByteArrayOutputStream audio=new ByteArrayOutputStream();boolean done=false;
  while(!done){int b0=in.read();if(b0==-1)break;int b1=in.read();if(b1==-1)break;int op=b0&0x0f;long len=b1&0x7f;
   if(len==126)len=(in.read()<<8)|in.read();else if(len==127){len=0;for(int i=0;i<8;i++)len=(len<<8)|in.read();}
   byte[] payload=new byte[(int)len];int off=0;while(off<len){int r=in.read(payload,off,(int)len-off);if(r==-1)break;off+=r;}
   if(op==8)break;
   if(op==2&&payload.length>2){int hl=((payload[0]&0xff)<<8)|(payload[1]&0xff);if(2+hl<payload.length)audio.write(payload,2+hl,payload.length-2-hl);}
   else if(op==1){String t=new String(payload,StandardCharsets.UTF_8);if(t.contains("Path:turn.end"))done=true;}
  }
  try{send(out,8,new byte[0]);}catch(Exception e){}s.close();
  return audio.toByteArray();}
 static void send(OutputStream out,int op,byte[] data)throws Exception{
  ByteArrayOutputStream f=new ByteArrayOutputStream();f.write(0x80|op);
  if(data.length<126)f.write(0x80|data.length);
  else if(data.length<65536){f.write(0x80|126);f.write(data.length>>8);f.write(data.length);}
  else{f.write(0x80|127);for(int i=7;i>=0;i--)f.write((int)(data.length>>(8*i)));}
  byte[] mask=new byte[4];new SecureRandom().nextBytes(mask);f.write(mask);
  for(int i=0;i<data.length;i++)f.write(data[i]^mask[i%4]);
  out.write(f.toByteArray());out.flush();}
}

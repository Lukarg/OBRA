package obra;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import javax.imageio.*;
import javax.imageio.stream.MemoryCacheImageInputStream;

final class Photo {
 final String png;
 final BufferedImage preview;
 private Photo(String data,BufferedImage image){png=data;preview=image;}
 private static byte[] clipboard(String... flags)throws IOException{
  List<String> cmd=new ArrayList<>();cmd.add("wl-paste");Collections.addAll(cmd,flags);
  Process p=new ProcessBuilder(cmd).start();
  Thread timer=new Thread(()->{
   try{if(!p.waitFor(5,TimeUnit.SECONDS))p.destroyForcibly();}
   catch(InterruptedException ignored){Thread.currentThread().interrupt();}
  },"Obra-portapapeles");
  timer.setDaemon(true);timer.start();
  try(InputStream in=p.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] block=new byte[16384];int n;
   while((n=in.read(block))!=-1){
    if(out.size()+n>24*1024*1024)throw new IOException("Imagen demasiado grande");
    out.write(block,0,n);
   }
   return out.toByteArray();
  }finally{p.destroy();}
 }
 static Photo paste()throws IOException{
  String types=new String(clipboard("--list-types"),"UTF-8");
  Set<String> available=new HashSet<>(Arrays.asList(types.split("\\r?\\n")));
  for(String mime:new String[]{"image/png","image/jpeg","image/bmp","image/gif"})
   if(available.contains(mime))return decode(clipboard("--no-newline","--type",mime));
  if(types.contains("image/"))throw new IOException("Copiá una imagen PNG o JPEG");
  return null;
 }
 static Photo encode(BufferedImage image)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  ImageIO.write(image,"png",out);
  return new Photo(Base64.getEncoder().encodeToString(out.toByteArray()),scale(image,240));
 }
 static Photo decode(byte[] source)throws IOException{
  try(MemoryCacheImageInputStream stream=new MemoryCacheImageInputStream(new ByteArrayInputStream(source))){
   Iterator<ImageReader> readers=ImageIO.getImageReaders(stream);
   if(!readers.hasNext())throw new IOException("Imagen inválida");
   ImageReader reader=readers.next();
   try{
    reader.setInput(stream,true,true);
    int w=reader.getWidth(0),h=reader.getHeight(0);
    if(w<1||h<1||w>16384||h>16384||(long)w*h>40000000)throw new IOException("Imagen demasiado grande");
    ImageReadParam params=reader.getDefaultReadParam();
    int step=Math.max(1,Math.max(w,h)/1600);
    params.setSourceSubsampling(step,step,0,0);
    BufferedImage image=scale(reader.read(0,params),1600);
    return encode(image);
   }finally{reader.dispose();}
  }
 }
 static BufferedImage scale(BufferedImage src,int max){
  double f=Math.min(1.0,(double)max/Math.max(src.getWidth(),src.getHeight()));
  int w=Math.max(1,(int)Math.round(src.getWidth()*f)),h=Math.max(1,(int)Math.round(src.getHeight()*f));
  BufferedImage dst=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
  Graphics2D g=dst.createGraphics();
  try{
   g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
   g.drawImage(src,0,0,w,h,null);
  }finally{g.dispose();}
  return dst;
 }
}

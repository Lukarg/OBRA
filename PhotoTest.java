package obra;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;
import java.util.Base64;
class PhotoTest {
 public static void main(String[] argv)throws Exception{
  BufferedImage input=new BufferedImage(1920,960,BufferedImage.TYPE_INT_RGB);
  File file=new File(argv[0]);
  ImageIO.write(input,"png",file);
  Photo photo=Photo.paste();
  if(photo.preview.getWidth()!=240||photo.preview.getHeight()!=120)throw new AssertionError();
  byte[] png=Base64.getDecoder().decode(photo.png);
  BufferedImage img=ImageIO.read(new ByteArrayInputStream(png));
  if(img.getWidth()!=1600||img.getHeight()!=800)throw new AssertionError();
  try{Photo.decode(new byte[9]);throw new AssertionError();}catch(IOException ok){}
  java.nio.file.Files.write(file.toPath(),png);
  System.out.println("PASS portapapeles simulado, PNG, miniatura y error de lectura");
 }
}

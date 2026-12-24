// Actual 1.12.2 GuiTextField, in the original Prism client namespace.
class FieldTest {
 public static void main(String[] args)throws Exception{
  bje field=new bje(0,null,0,0,210,12);
  field.f(480);field.a(false);java.lang.reflect.Field focus=bje.class.getDeclaredField("p");focus.setAccessible(true);focus.setBoolean(field,true);
  String prompt="Hacé un puente de piedra";
  for(char ch:prompt.toCharArray())field.a(ch,0);
  if(!prompt.equals(field.b())||!field.c().isEmpty())throw new AssertionError(field.b());
  field.b(" y madera");
  if(!field.b().equals(prompt+" y madera"))throw new AssertionError();
  System.out.println("PASS texto 1.12.2: "+field.b());
 }
}

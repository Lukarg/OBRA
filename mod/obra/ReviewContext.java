package obra;

import java.util.*;
import static obra.Engine.check;

/** Decision rules shared by the HUD and server. The server never trusts a client-side button. */
final class ReviewContext {
 final String prompt;
 final Map<String,Object> options;
 ReviewContext(String prompt,Map<String,Object> options){
  this.prompt=prompt.trim();this.options=options;
 }
 boolean matches(String current,Map<String,Object> chosen){
  return prompt.equals(current.trim())&&options.equals(chosen);
 }
 static boolean keep(Wire.Data prior,Wire.Data now,String key,boolean ghost){
  return key!=null&&now.canReview&&!now.partial&&prior.anchor!=null&&prior.anchor.equals(now.anchor)
    &&prior.dim==now.dim&&Objects.equals(prior.mode,now.mode)
    &&(ghost?key.equals(now.visible):now.visible==null);
 }
 static void checkAction(Engine e,Wire.Data q){
  if(q.id==null||!Arrays.asList("wallScan","wallPlan","editar","confirmar","deshacer","rehacer","recuperar").contains(q.op))return;
  check(q.dim==e.dim,"Cambiaste de dimensión. Volvé a abrir el Taller");
  // An order that carries its own target may arrive before the client knows there is a site.
  if(q.anchor==null&&(e.s==null||"editar".equals(q.op)&&Editor.opening(q.message)!=null))return;
  check(e.s!=null&&e.s.token.equals(q.anchor),"Cambió el sitio. Volvé a abrir el Taller");
 }
}

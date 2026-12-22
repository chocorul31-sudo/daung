import javax.tools.*;
import com.sun.source.util.JavacTask;
import java.util.*;
import java.nio.file.*;
public class SyntaxCheck {
 public static void main(String[] args)throws Exception {
  JavaCompiler c=ToolProvider.getSystemJavaCompiler();
  DiagnosticCollector<JavaFileObject> d=new DiagnosticCollector<>();
  try(StandardJavaFileManager f=c.getStandardFileManager(d,null,java.nio.charset.StandardCharsets.UTF_8)){
   var paths=Files.walk(Path.of(args[0])).filter(p->p.toString().endsWith(".java")).map(Path::toFile).toList();
   JavacTask task=(JavacTask)c.getTask(null,f,d,List.of("-proc:none"),null,f.getJavaFileObjectsFromFiles(paths));task.parse();
   for(var a:d.getDiagnostics())System.out.println(a);
   if(d.getDiagnostics().stream().anyMatch(a->a.getKind()==Diagnostic.Kind.ERROR))throw new RuntimeException("Syntax failed");
   System.out.println("Java syntax PASS: "+paths.size()+" files");
  }
 }
}

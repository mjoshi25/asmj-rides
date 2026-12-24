package in.asmj.ride.service;

import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Small dependency-free PDF invoice renderer for printable booking summaries. */
@Service
public class SimplePdfService {
 public byte[] render(String title, List<String> lines) {
  try {
   StringBuilder stream=new StringBuilder("BT\n/F1 18 Tf\n50 790 Td\n(").append(esc(title)).append(") Tj\n/F1 10 Tf\n");
   for(String line:lines){boolean heading=line.equals("CUSTOMER & VEHICLE")||line.equals("JOURNEY DETAILS")||line.equals("FARE & PAYMENT")||line.startsWith("FINAL PAYABLE:");stream.append(heading?"/F2 10 Tf\n0 -22 Td\n(":"/F1 10 Tf\n0 -17 Td\n(").append(esc(line)).append(") Tj\n");}
   stream.append("ET"); byte[] content=stream.toString().getBytes(StandardCharsets.ISO_8859_1);
   ByteArrayOutputStream out=new ByteArrayOutputStream(); java.util.List<Integer> offsets=new java.util.ArrayList<>();
   write(out,"%PDF-1.4\n");
   obj(out,offsets,1,"<< /Type /Catalog /Pages 2 0 R >>");
   obj(out,offsets,2,"<< /Type /Pages /Kids [3 0 R] /Count 1 >>");
   obj(out,offsets,3,"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R /F2 6 0 R >> >> /Contents 5 0 R >>");
   obj(out,offsets,4,"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>");
   offsets.add(out.size()); write(out,"5 0 obj\n<< /Length "+content.length+" >>\nstream\n");out.write(content);write(out,"\nendstream\nendobj\n");
   obj(out,offsets,6,"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>");
   int xref=out.size();write(out,"xref\n0 7\n0000000000 65535 f \n");for(int p:offsets)write(out,String.format(java.util.Locale.ROOT,"%010d 00000 n \n",p));write(out,"trailer\n<< /Size 7 /Root 1 0 R >>\nstartxref\n"+xref+"\n%%EOF");return out.toByteArray();
  } catch(Exception e){throw new IllegalStateException("Could not generate invoice PDF",e);}
 }
 public byte[] renderRental(List<String> lines) {
  List<String> formatted=new java.util.ArrayList<>();
  for(String line:lines){
   String remaining=line;
   while(remaining.length()>85){int split=remaining.lastIndexOf(' ',85);if(split<1)split=85;formatted.add(remaining.substring(0,split));remaining=remaining.substring(split).trim();}
   formatted.add(remaining);
  }
  return render("ASMJ RIDES  |  RENTAL INVOICE",formatted);
 }
 private static String esc(String s){if(s==null)return "";return s.replace("\\","\\\\").replace("(","\\(").replace(")","\\)").replaceAll("[\\r\\n]+"," ").replaceAll("[^\\x20-\\x7E]","?");}
 private static void obj(ByteArrayOutputStream out,List<Integer> offsets,int n,String body)throws Exception{offsets.add(out.size());write(out,n+" 0 obj\n"+body+"\nendobj\n");}
 private static void write(ByteArrayOutputStream out,String s)throws Exception{out.write(s.getBytes(StandardCharsets.ISO_8859_1));}
}

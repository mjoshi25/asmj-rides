package in.asmj.ride.service;

import org.springframework.stereotype.Service;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class SimplePdfService {
 private static final Set<String> HEADINGS=Set.of("CUSTOMER & VEHICLE","JOURNEY DETAILS","FARE & PAYMENT");
 private static class Page {StringBuilder s=new StringBuilder(); float y=742;}
 public byte[] renderRental(List<String> lines){return render("RENTAL INVOICE",lines);}
 public byte[] render(String title,List<String> lines){
  try{
   List<Page> pages=new ArrayList<>(); Page p=new Page();pages.add(p); header(p,title,lines);
   for(String line:lines){
    if(line==null)continue;
    boolean heading=HEADINGS.contains(line);
    if(title.startsWith("ASMJ RIDES")&&line.startsWith("Customer:")){section(p,"CUSTOMER & JOURNEY DETAILS");}
    if(title.startsWith("ASMJ RIDES")&&line.startsWith("Initial system estimate:")){section(p,"FARE & PAYMENT");}
    boolean total=line.startsWith("FINAL PAYABLE:")||line.startsWith("Final payable amount:");
    int sep=line.indexOf(": ");String label=sep<0?line:line.substring(0,sep),value=sep<0?"":line.substring(sep+2);
    if(line.startsWith("INVOICE  |  ")||line.startsWith("Booking reference:"))continue;
    if(heading){if(p.y<115){p=new Page();pages.add(p);header(p,title,lines);} section(p,line);continue;}
    List<String> wrapped=wrap(value.isEmpty()?label:value,60);float h=Math.max(24,wrapped.size()*13+10);
    if(p.y-h<83){p=new Page();pages.add(p);header(p,title,lines);}
    if(total){rect(p.s,45,p.y-h,505,h,"0.91 0.95 0.98");}
    else if(((int)p.y)%2==0)rect(p.s,45,p.y-h,505,h,"0.97 0.98 0.99");
    text(p.s,55,p.y-16,total?11:9,total,"0.15 0.22 0.32",label);
    boolean amount=value.matches("-?INR [0-9,]+(\\.[0-9]+)?");
    for(int i=0;i<wrapped.size();i++){String w=wrapped.get(i);if(amount&&i==0)right(p.s,540,p.y-16,total?13:9,true,"0.12 0.27 0.40",w);else text(p.s,245,p.y-16-i*13,total?13:9,total,"0.18 0.22 0.28",w);}
    p.y-=h;line(p.s,45,p.y,550,p.y,"0.88 0.90 0.93");
   }
   for(int i=0;i<pages.size();i++){watermark(pages.get(i));footer(pages.get(i),i+1,pages.size());}
   return pdf(pages);
  }catch(Exception e){throw new IllegalStateException("Could not generate invoice PDF",e);}
 }
 private static void header(Page p,String title,List<String> lines){

  rect(p.s,0,766,595,76,"0.10 0.23 0.37");logo(p.s,45,785);
  right(p.s,550,808,15,true,"1 1 1",title);String ref=lines.stream().filter(x->x.startsWith("INVOICE  |  ")||x.startsWith("Booking: ")).findFirst().orElse("");right(p.s,550,787,9,false,"0.83 0.89 0.96",ref);
  p.y=746;
 }
 // Vector recreation of the existing ASMJ Ride SVG icon, with the invoice brand name.
 private static void logo(StringBuilder s,float x,float y){
  s.append("q 1 0 0 1 ").append(x).append(' ').append(y).append(" cm\n");
  rect(s,0,0,46,46,"0.06 0.14 0.24");
  s.append("0.18 0.83 0.65 rg 23 42 m 40 12 l 6 12 l h f\n0.06 0.14 0.24 rg 23 31 m 15 17 l 31 17 l h f\n1 1 1 RG 2 w 10 10 m 36 10 l S Q\n");
  text(s,x+56,y+27,15,true,"1 1 1","ASMJ");text(s,x+56,y+9,15,true,"0.18 0.83 0.65","RIDES");
 }
 private static void watermark(Page p){
  // Draw over opaque table fills but beneath the footer; pale enough to preserve legibility.
  p.s.append("q BT /F2 54 Tf 0.89 0.92 0.95 rg 0.819 0.574 -0.574 0.819 105 325 Tm (ASMJ RIDES) Tj ET Q\n");
 }
 private static void section(Page p,String heading){p.y-=12;rect(p.s,45,p.y-25,505,25,"0.89 0.93 0.97");text(p.s,55,p.y-16,10,true,"0.10 0.23 0.37",heading);p.y-=25;}
 private static void footer(Page p,int n,int count){line(p.s,45,65,550,65,"0.75 0.80 0.86");text(p.s,45,48,9,true,"0.15 0.27 0.40","This is a system-generated invoice and does not require a signature.");text(p.s,45,33,8,false,"0.35 0.40 0.47","Generated from booking records. Retain payment proof for your records.");right(p.s,550,33,8,false,"0.35 0.40 0.47","Page "+n+" / "+count);}
 private static List<String> wrap(String s,int max){List<String> out=new ArrayList<>();StringBuilder b=new StringBuilder();for(String word:s.replaceAll("[\\r\\n]+"," ").split("\\s+")){while(word.length()>max){if(b.length()>0){out.add(b.toString());b.setLength(0);}out.add(word.substring(0,max));word=word.substring(max);}if(b.length()+word.length()+1>max){out.add(b.toString());b.setLength(0);}if(b.length()>0)b.append(' ');b.append(word);}if(b.length()>0)out.add(b.toString());if(out.isEmpty())out.add("");return out;}
 private static void text(StringBuilder s,float x,float y,int size,boolean bold,String color,String value){s.append("BT ").append(color).append(" rg /F").append(bold?2:1).append(' ').append(size).append(" Tf 1 0 0 1 ").append(x).append(' ').append(y).append(" Tm (").append(esc(value)).append(") Tj ET\n");}
 private static void right(StringBuilder s,float x,float y,int size,boolean bold,String color,String value){text(s,x-width(value,size,bold),y,size,bold,color,value);}
 private static float width(String value,int size,boolean bold){float w=0;String widths=bold?"278 278 355 556 556 889 722 238 333 333 389 584 278 333 278 278 556 556 556 556 556 556 556 556 556 556 333 333 584 584 584 611 975 722 722 722 722 667 611 778 722 278 556 722 611 833 722 778 667 778 722 667 611 722 667 944 667 667 611 333 278 333 584 556 333 556 611 556 611 556 333 611 611 278 278 556 278 889 611 611 611 611 389 556 333 611 556 778 556 556 500 389 280 389 584": "278 278 355 556 556 889 667 191 333 333 389 584 278 333 278 278 556 556 556 556 556 556 556 556 556 556 278 278 584 584 584 556 1015 667 667 722 722 667 611 778 722 278 500 667 556 833 722 778 667 778 722 667 611 722 667 944 667 667 611 278 278 278 469 556 222 556 556 500 556 556 278 556 556 222 222 500 222 833 556 556 556 556 333 500 278 556 500 722 500 500 500 334 260 334 584";String[] a=widths.split(" ");for(char c:value.toCharArray())w+=c>=32&&c<=126?Integer.parseInt(a[c-32]):556;return w*size/1000;}
 private static void rect(StringBuilder s,float x,float y,float w,float h,String color){s.append("q ").append(color).append(" rg ").append(x).append(' ').append(y).append(' ').append(w).append(' ').append(h).append(" re f Q\n");}
 private static void line(StringBuilder s,float x,float y,float xx,float yy,String color){s.append("q ").append(color).append(" RG 0.5 w ").append(x).append(' ').append(y).append(" m ").append(xx).append(' ').append(yy).append(" l S Q\n");}
 private static String esc(String s){return s.replace("\\","\\\\").replace("(","\\(").replace(")","\\)").replaceAll("[^\\x20-\\x7E]","?");}
 private static byte[] pdf(List<Page> pages)throws Exception{ByteArrayOutputStream out=new ByteArrayOutputStream();List<Integer> offsets=new ArrayList<>();write(out,"%PDF-1.4\n");int font1=3+pages.size()*2,font2=font1+1;obj(out,offsets,1,"<< /Type /Catalog /Pages 2 0 R >>");StringBuilder kids=new StringBuilder();for(int i=0;i<pages.size();i++)kids.append(3+i*2).append(" 0 R ");obj(out,offsets,2,"<< /Type /Pages /Kids ["+kids+"] /Count "+pages.size()+" >>");for(int i=0;i<pages.size();i++){int pn=3+i*2,cn=pn+1;obj(out,offsets,pn,"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 "+font1+" 0 R /F2 "+font2+" 0 R >> >> /Contents "+cn+" 0 R >>");byte[] bytes=pages.get(i).s.toString().getBytes(StandardCharsets.ISO_8859_1);offsets.add(out.size());write(out,cn+" 0 obj\n<< /Length "+bytes.length+" >>\nstream\n");out.write(bytes);write(out,"endstream\nendobj\n");}obj(out,offsets,font1,"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>");obj(out,offsets,font2,"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>");int xref=out.size();write(out,"xref\n0 "+(offsets.size()+1)+"\n0000000000 65535 f \n");for(int offset:offsets)write(out,String.format(Locale.ROOT,"%010d 00000 n \n",offset));write(out,"trailer\n<< /Size "+(offsets.size()+1)+" /Root 1 0 R >>\nstartxref\n"+xref+"\n%%EOF");return out.toByteArray();}
 private static void obj(ByteArrayOutputStream out,List<Integer> offsets,int n,String body)throws Exception{offsets.add(out.size());write(out,n+" 0 obj\n"+body+"\nendobj\n");}
 private static void write(ByteArrayOutputStream out,String s)throws Exception{out.write(s.getBytes(StandardCharsets.ISO_8859_1));}
}

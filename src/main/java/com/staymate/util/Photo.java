package com.staymate.util;

import jakarta.servlet.http.Part;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Locale;
import javax.imageio.*;
import static com.staymate.util.Fields.check;

public final class Photo {
    private Photo() {}
    public static byte[] read(Part part) {
        check(part!=null && part.getSize()>0 && part.getSize()<=5242880,"Choose a picture up to 5 MB.");
        String name=part.getSubmittedFileName().toLowerCase(Locale.ROOT);
        String ext=name.substring(name.lastIndexOf('.')+1);
        if(ext.equals("jpg")) ext="jpeg";
        check(java.util.Set.of("jpeg","png","webp").contains(ext),"Choose a JPG, PNG or WebP image.");
        try(var in=part.getInputStream();var stream=ImageIO.createImageInputStream(in)) {
            var readers=ImageIO.getImageReaders(stream);
            check(readers.hasNext(),"The file is not a readable image.");
            var reader=readers.next();
            try {
                check(reader.getFormatName().equalsIgnoreCase(ext),"Image format and extension disagree.");
                reader.setInput(stream);
                int w=reader.getWidth(0),h=reader.getHeight(0);
                check(w>0 && h>0 && (long)w*h<=16000000,"Use an image of at most 16 megapixels.");
                double ratio=Math.min(1.0,1600.0/Math.max(w,h));
                var out=new BufferedImage(Math.max(1,(int)(w*ratio)),Math.max(1,(int)(h*ratio)),BufferedImage.TYPE_INT_RGB);
                var g=out.createGraphics();
                try {
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g.drawImage(reader.read(0),0,0,out.getWidth(),out.getHeight(),Color.WHITE,null);
                } finally { g.dispose(); }
                var bytes=new ByteArrayOutputStream();
                ImageIO.write(out,"jpeg",bytes);
                return bytes.toByteArray();
            } finally { reader.dispose(); }
        } catch(IOException e) { throw new IllegalArgumentException("Could not decode this image."); }
    }
}

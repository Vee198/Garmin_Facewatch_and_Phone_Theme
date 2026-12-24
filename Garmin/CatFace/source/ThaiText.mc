// ThaiText.mc - draws Thai with our own font (the watch has no Thai font).
// Vowels and tone marks are separate glyphs; this puts them above / below the consonant.
import Toybox.Graphics;
import Toybox.Lang;

module ThaiText {

    // Draws str from the left edge x and stops before maxW pixels.
    function draw(dc as Dc, x as Number, y as Number, font, str as String, maxW as Number) as Void {
        var ch = str.toCharArray();
        var cur = x;
        var last = 0;                                   // the consonant that carries the marks
        var above = false;                              // is there already a vowel above it?
        for (var i = 0; i < ch.size(); i += 1) {
            var c = ch[i].toNumber();
            if (c == 0x0E33) {                          // SARA AM = small circle + SARA AA
                mark(dc, cur, y, font, 0x0E4D, last);
                c = 0x0E32;
            }
            var upper = (c == 0x0E31) || (c >= 0x0E34 && c <= 0x0E37) || c == 0x0E47 || c == 0x0E4D || c == 0x0E4E;
            var tone  = (c >= 0x0E48 && c <= 0x0E4C);
            var lower = (c >= 0x0E38 && c <= 0x0E3A);
            if (upper || tone || lower) {
                var am = (i + 1 < ch.size()) && ch[i + 1].toNumber() == 0x0E33;
                if (tone && (above || am)) { c = 0xE000 + c - 0x0E48; }      // raised copy
                mark(dc, cur, y, font, c, last);
                if (upper) { above = true; }
            } else {
                var s = c.toChar().toString();
                var w = dc.getTextWidthInPixels(s, font);
                if (cur + w > x + maxW) { return; }
                dc.drawText(cur, y, font, s, Graphics.TEXT_JUSTIFY_LEFT);
                cur += w;
                last = c;
                above = false;
            }
        }
    }

    function mark(dc as Dc, cur as Number, y as Number, font, c as Number, last as Number) as Void {
        var s = c.toChar().toString();
        var shift = (last == 0x0E1B || last == 0x0E1D || last == 0x0E1F) ? 5 : 1;   // tall consonants
        dc.drawText(cur - shift - dc.getTextWidthInPixels(s, font), y, font, s, Graphics.TEXT_JUSTIFY_LEFT);
    }
}

package top.suzuki.sukawallet;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;

/** Original View-based styling inspired by the Miuix / Material split in KernelSU. */
final class UiStyle {
    final boolean material, dark, glass;
    final int background, surface, ink, muted, accent, onAccent;
    final int ambientPrimary, ambientSecondary;
    static String mode(Context c) { return c.getSharedPreferences("appearance",0).getString("style","miuix"); }
    static void set(Context c,String mode) { c.getSharedPreferences("appearance",0).edit().putString("style",mode).apply(); }
    static UiStyle of(Context c) { return new UiStyle(c); }
    private UiStyle(Context c) {
        material=mode(c).equals("material");
        glass=!material;
        dark=(c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        if(material && Build.VERSION.SDK_INT>=31) {
            background=c.getColor(dark?android.R.color.system_neutral1_900:android.R.color.system_neutral1_10);
            surface=c.getColor(dark?android.R.color.system_neutral2_800:android.R.color.system_neutral2_50);
            ink=c.getColor(dark?android.R.color.system_neutral1_50:android.R.color.system_neutral1_900);
            muted=c.getColor(dark?android.R.color.system_neutral2_200:android.R.color.system_neutral2_600);
            accent=c.getColor(dark?android.R.color.system_accent1_200:android.R.color.system_accent1_600);
            onAccent=c.getColor(dark?android.R.color.system_accent1_800:android.R.color.system_accent1_0);
            ambientPrimary=accent;
            ambientSecondary=c.getColor(dark?android.R.color.system_accent3_200:android.R.color.system_accent2_200);
        } else {
            background=material?(dark?0xFF11141C:0xFFF6F7FB):(dark?0xFF000000:0xFFFFFFFF);
            surface=dark?(material?0xFF1D2230:0xB31E222D):0xD6FFFFFF;
            ink=dark?(material?0xFFF0F2FA:0xF5FFFFFF):0xFF1A2030;
            muted=dark?(material?0xFFA7B0C3:0xFF9EA6B8):0xFF6B7489;
            accent=material?(dark?0xFFD0BCFF:0xFF6750A4):0xFF4964DF;
            onAccent=material&&dark?0xFF381E72:0xFFFFFFFF;
            if(!material && Build.VERSION.SDK_INT>=31) {
                int sysPrimary=c.getColor(dark?android.R.color.system_accent1_400:android.R.color.system_accent1_200);
                int sysSecondary=c.getColor(dark?android.R.color.system_accent3_400:android.R.color.system_accent2_200);
                ambientPrimary=blendRgb(dark?0xFF4B6EF5:0xFF6E8BFF,sysPrimary,0.48f);
                ambientSecondary=blendRgb(dark?0xFF6E56CF:0xFF9BB4FF,sysSecondary,0.45f);
            } else {
                ambientPrimary=dark?0xFF4B6EF5:0xFF7B96FF;
                ambientSecondary=dark?0xFF6B53C8:0xFFA3B8FF;
            }
        }
    }
    private static int blendRgb(int a,int b,float ratio){
        float inv=1f-ratio;
        int r=Math.round(Color.red(a)*inv+Color.red(b)*ratio);
        int g=Math.round(Color.green(a)*inv+Color.green(b)*ratio);
        int bl=Math.round(Color.blue(a)*inv+Color.blue(b)*ratio);
        return Color.rgb(r,g,bl);
    }
}

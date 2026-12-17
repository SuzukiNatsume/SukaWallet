package top.suzuki.sukawallet;

import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Local about and license page; external profile opens in the user's chosen app. */
public final class AboutActivity extends SecureActivity {
    private UiStyle ui;
    @Override public void onCreate(Bundle state){
        ui=UiStyle.of(this);
        if(ui.dark)setTheme(android.R.style.Theme_Material_NoActionBar);
        super.onCreate(state);
        boolean embedded=getIntent().getBooleanExtra("embedded",false);
        if(embedded)renderMiuixAbout();
        else if(ui.glass)renderGlassAbout();
        else renderMaterialAbout();
        if(!embedded && getWindow().getInsetsController()!=null){int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;getWindow().getInsetsController().setSystemBarsAppearance(ui.dark?0:flags,flags);}
    }
    private void renderGlassAbout(){
        SettingsLook look=new SettingsLook(this);
        SoftGlass.BackdropHost root=new SoftGlass.BackdropHost(this,ui);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.setBackgroundColor(Color.TRANSPARENT);
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(20),look.px(56)+dp(4),dp(20),dp(32));scroll.addView(body);
        TextView title=text(getString(R.string.about),32,ui.ink);look.title(title);title.setPadding(dp(6),0,dp(6),0);body.addView(title);
        LinearLayout hero=new LinearLayout(this);hero.setOrientation(LinearLayout.VERTICAL);hero.setGravity(Gravity.CENTER_HORIZONTAL);hero.setPadding(dp(20),dp(24),dp(20),dp(22));
        SoftGlass.attachGroupSurface(hero,ui,dp(24));
        ImageView icon=new ImageView(this);icon.setImageResource(R.mipmap.ic_launcher);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams iconParams=new LinearLayout.LayoutParams(dp(80),dp(80));iconParams.bottomMargin=dp(14);hero.addView(icon,iconParams);
        TextView name=text("SukaWallet",26,ui.ink);name.setGravity(Gravity.CENTER);hero.addView(name);
        String version="";try{version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
        TextView versionView=text(version,16,ui.muted);versionView.setGravity(Gravity.CENTER);versionView.setPadding(0,dp(4),0,0);hero.addView(versionView);
        LinearLayout.LayoutParams heroParams=new LinearLayout.LayoutParams(-1,-2);heroParams.topMargin=dp(20);heroParams.bottomMargin=dp(14);body.addView(hero,heroParams);
        LinearLayout infoCard=new LinearLayout(this);infoCard.setOrientation(LinearLayout.VERTICAL);
        SoftGlass.attachGroupSurface(infoCard,ui,dp(20));
        LinearLayout authorRow=new LinearLayout(this);authorRow.setOrientation(LinearLayout.VERTICAL);authorRow.setPadding(dp(18),dp(16),dp(18),dp(16));authorRow.setMinimumHeight(dp(56));
        SoftGlass.attachRowGlow(authorRow,ui);authorRow.setFocusable(true);authorRow.setContentDescription("SuzukiNatsume, GitHub");
        TextView author=text(getString(R.string.author)+" · GitHub",15,ui.muted);authorRow.addView(author);
        TextView profile=text("SuzukiNatsume",19,ui.accent);profile.setPadding(0,dp(4),0,0);authorRow.addView(profile);
        authorRow.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/SuzukiNatsume")));}catch(ActivityNotFoundException e){Toast.makeText(this,R.string.component_error,Toast.LENGTH_SHORT).show();}});
        infoCard.addView(authorRow,new LinearLayout.LayoutParams(-1,-2));
        View divider=new View(this);divider.setBackgroundColor(ui.dark?0x1AFFFFFF:0x14202738);
        LinearLayout.LayoutParams dlp=new LinearLayout.LayoutParams(-1,Math.max(1,(int)(.75f*getResources().getDisplayMetrics().density+.5f)));dlp.setMarginStart(dp(18));dlp.setMarginEnd(dp(18));infoCard.addView(divider,dlp);
        TextView licenseTitle=text("MIT License",18,ui.ink);licenseTitle.setPadding(dp(18),dp(16),dp(18),dp(16));infoCard.addView(licenseTitle,new LinearLayout.LayoutParams(-1,-2));
        body.addView(infoCard,new LinearLayout.LayoutParams(-1,-2));
        root.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
        View back=Navigation.back(this,()->finish(),0);
        FrameLayout.LayoutParams backParams=new FrameLayout.LayoutParams((int)(48*look.unit),look.px(40),Gravity.TOP|Gravity.START);
        backParams.topMargin=look.px(8);backParams.setMarginStart(look.px(20));
        root.addView(back,backParams);
        root.bindScroll(scroll);
        root.registerGlassOverlay(back,look.px(20),SoftGlass.KIND_NAV_PILL,16f,true);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            backParams.topMargin=bars.top+look.px(8);backParams.setMarginStart(bars.left+look.px(20));back.setLayoutParams(backParams);
            scroll.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;
        });
        getWindow().setDecorFitsSystemWindows(false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        setContentView(root);
    }
    private void renderMiuixAbout(){
        Miuix.Colors colors=Miuix.colors(this);
        Miuix.Scaffold scaffold=new Miuix.Scaffold(this,colors,getString(R.string.about),this::finish);
        LinearLayout body=scaffold.body;

        LinearLayout hero=Miuix.card(this,colors);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(Miuix.dp(this,20),Miuix.dp(this,24),Miuix.dp(this,20),Miuix.dp(this,22));
        ImageView icon=new ImageView(this);
        icon.setImageResource(R.mipmap.ic_launcher);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams iconLp=new LinearLayout.LayoutParams(Miuix.dp(this,76),Miuix.dp(this,76));
        iconLp.bottomMargin=Miuix.dp(this,12);
        hero.addView(icon,iconLp);
        TextView name=new TextView(this);
        name.setText(R.string.app_name);
        name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP,24);
        name.setTypeface(Miuix.mediumTypeface());
        name.setTextColor(colors.onBackground);
        name.setGravity(Gravity.CENTER);
        hero.addView(name);
        String version="";try{version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
        TextView versionView=new TextView(this);
        versionView.setText(version);
        versionView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP,14);
        versionView.setTypeface(Miuix.regularTypeface());
        versionView.setTextColor(colors.onSurfaceVariantSummary);
        versionView.setGravity(Gravity.CENTER);
        versionView.setPadding(0,Miuix.dp(this,4),0,0);
        hero.addView(versionView);
        Miuix.addCard(body,this,hero);

        LinearLayout infoCard=Miuix.card(this,colors);
        infoCard.addView(Miuix.arrowRow(this,colors,getString(R.string.author)+" · GitHub","SuzukiNatsume",()->{
            try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/SuzukiNatsume")));}
            catch(ActivityNotFoundException e){Toast.makeText(this,R.string.component_error,Toast.LENGTH_SHORT).show();}
        }));
        infoCard.addView(Miuix.plainRow(this,colors,"MIT License",null,null));
        Miuix.addCard(body,this,infoCard);

        setContentView(scaffold.root);
        Miuix.applySystemBars(this,colors);
    }
    private void renderMaterialAbout(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(ui.background);
        root.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;});
        root.addView(Navigation.back(this,()->finish(),0));
        ScrollView scroll=new ScrollView(this);LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(26),dp(4),dp(26),dp(32));scroll.addView(body);
        TextView title=text(getString(R.string.about),32,ui.ink);body.addView(title);
        ImageView icon=new ImageView(this);icon.setImageResource(R.mipmap.ic_launcher);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams iconParams=new LinearLayout.LayoutParams(dp(80),dp(80));iconParams.gravity=Gravity.CENTER_HORIZONTAL;iconParams.topMargin=dp(28);iconParams.bottomMargin=dp(16);body.addView(icon,iconParams);
        TextView name=text("SukaWallet",26,ui.ink);name.setGravity(Gravity.CENTER);body.addView(name);
        String version="";try{version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
        TextView versionView=text(version,16,ui.muted);versionView.setGravity(Gravity.CENTER);body.addView(versionView);
        TextView author=text(getString(R.string.author)+" · GitHub",18,ui.ink);author.setPadding(0,dp(32),0,dp(8));body.addView(author);
        TextView profile=text("SuzukiNatsume",20,ui.accent);profile.setPadding(0,dp(12),0,dp(12));profile.setMinHeight(dp(48));profile.setFocusable(true);profile.setContentDescription("SuzukiNatsume, GitHub");
        android.content.res.TypedArray attrs=obtainStyledAttributes(new int[]{android.R.attr.selectableItemBackground});profile.setBackground(attrs.getDrawable(0));attrs.recycle();
        profile.setOnClickListener(v->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/SuzukiNatsume")));}catch(ActivityNotFoundException e){Toast.makeText(this,R.string.component_error,Toast.LENGTH_SHORT).show();}});body.addView(profile);
        TextView licenseTitle=text("MIT License",22,ui.ink);licenseTitle.setPadding(0,dp(28),0,dp(12));body.addView(licenseTitle);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
    }
    private TextView text(String value,int size,int color){TextView view=new TextView(this);view.setText(value);view.setTextSize(size);view.setTextColor(color);view.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));return view;}
    private int dp(float value){return (int)(value*getResources().getDisplayMetrics().density+.5f);}
}

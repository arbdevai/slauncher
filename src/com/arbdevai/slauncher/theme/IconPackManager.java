package com.arbdevai.slauncher.theme;

import android.content.ComponentName;
import android.content.Context;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.Log;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Standard ADW-style icon pack support (own code): reads appfilter.xml
 * from the selected pack (res/xml/appfilter, fallback assets/appfilter.xml)
 * mapping ComponentInfo{pkg/class} -> drawable name, then loads that
 * drawable from the pack's resources. Apps not in the pack return null
 * and fall back to their normal system-shaped/themed icon.
 */
public final class IconPackManager {
    private static final String TAG = "SLauncherIconPack";

    private static String sLoadedPack;
    private static Resources sPackRes;
    private static Map<String, String> sMap = new HashMap<>();

    private IconPackManager() {}

    public static synchronized Drawable getPackIcon(
            Context context, ComponentName component, int iconDpi) {
        String pack = ThemePrefs.iconPack(context);
        if (TextUtils.isEmpty(pack) || component == null) {
            return null;
        }
        if (!pack.equals(sLoadedPack)) {
            load(context, pack);
        }
        if (sPackRes == null) {
            return null;
        }
        String drawableName = sMap.get(component.flattenToString());
        if (drawableName == null) {
            drawableName = sMap.get(component.getPackageName());
        }
        if (TextUtils.isEmpty(drawableName)) {
            return null;
        }
        int id = sPackRes.getIdentifier(drawableName, "drawable", pack);
        if (id == 0) {
            id = sPackRes.getIdentifier(drawableName, "mipmap", pack);
        }
        if (id == 0) {
            return null;
        }
        try {
            return iconDpi > 0
                    ? sPackRes.getDrawableForDensity(id, iconDpi, null)
                    : sPackRes.getDrawable(id, null);
        } catch (Exception e) {
            Log.w(TAG, "Failed loading pack drawable " + drawableName, e);
            return null;
        }
    }

    private static void load(Context context, String pack) {
        sLoadedPack = pack;
        sPackRes = null;
        sMap = new HashMap<>();
        try {
            Resources res = context.getPackageManager().getResourcesForApplication(pack);
            XmlPullParser parser = null;
            int xmlId = res.getIdentifier("appfilter", "xml", pack);
            if (xmlId != 0) {
                parser = res.getXml(xmlId);
            } else {
                InputStream in = res.getAssets().open("appfilter.xml");
                XmlPullParserFactory f = XmlPullParserFactory.newInstance();
                f.setNamespaceAware(false);
                parser = f.newPullParser();
                parser.setInput(in, "UTF-8");
            }
            int type;
            while ((type = parser.next()) != XmlPullParser.END_DOCUMENT) {
                if (type != XmlPullParser.START_TAG || !"item".equals(parser.getName())) {
                    continue;
                }
                String comp = parser.getAttributeValue(null, "component");
                String drawable = parser.getAttributeValue(null, "drawable");
                if (TextUtils.isEmpty(comp) || TextUtils.isEmpty(drawable)) {
                    continue;
                }
                // ComponentInfo{com.example/com.example.MainActivity}
                int open = comp.indexOf('{');
                int close = comp.lastIndexOf('}');
                String flat = (open >= 0 && close > open)
                        ? comp.substring(open + 1, close) : comp;
                ComponentName cn = ComponentName.unflattenFromString(flat);
                sMap.put(cn != null ? cn.flattenToString() : flat, drawable);
            }
            if (parser instanceof XmlResourceParser) {
                ((XmlResourceParser) parser).close();
            }
            sPackRes = res;
            Log.i(TAG, "Loaded icon pack " + pack + " with " + sMap.size() + " mappings");
        } catch (Exception e) {
            Log.w(TAG, "Failed loading icon pack " + pack, e);
            sPackRes = null;
            sMap = new HashMap<>();
        }
    }
}

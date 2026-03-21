package com.cscodetech.foodzippy.utiles;

import android.content.Context;
import android.util.Log;

/**
 * Legacy progress bar class - now uses GlobalLoader with GIF animation
 * This class is kept for backward compatibility
 * 
 * @deprecated Use GlobalLoader directly for new implementations
 */
@Deprecated
public class CustPrograssbar {

    public void prograssCreate(Context context) {
        try {
            GlobalLoader.showLoader(context, "Please wait...");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void prograssCreate(Context context, String message) {
        try {
            GlobalLoader.showLoader(context, message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void closePrograssBar() {
        try {
            GlobalLoader.hideLoader();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

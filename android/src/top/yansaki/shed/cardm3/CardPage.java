package top.yansaki.shed.cardm3;

import android.content.Context;
import android.view.View;

/**
 * Contract for each primary page inside CardEditorActivity.
 * Views are built once and refreshed on revisit so partial user edits are never lost.
 */
public interface CardPage {

    interface Host {
        Context context();
        CardModel model();
        void scheduleSave();
        void flushNow();
        void refreshAll();
        void refreshHeader();
        void switchPage(int pageIndex);
        void pickImportCard();
        void pickAvatarImage();
        void clearAvatarImage();
        void exportJson();
        void exportPng();
        void newCardWithConfirm();
        void loadFromTavern();
        void jumpToLegacyTab(String tabId);
        void toast(String msg);
        String getLastExportSummary();
    }

    View build(Context ctx, Host host);
    void refresh();
    boolean onBackPressed();
}

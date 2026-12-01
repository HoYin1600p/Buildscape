package com.kingodogo.buildscape.cfgscreen.ui;

/**
 * Click hit-testing helpers for main and side-panel configuration rows.
 */
public final class ConfigScreenHitTests {

    private ConfigScreenHitTests() {}

    public static boolean checkToggleClick(double mouseX, double mouseY, int x, int y, int w, int h, int clipY, int clipH) {
        if (y < clipY || y + h > clipY + clipH) return false;
        int btnW = 38;
        int btnH = 15;
        int btnX = x + w - btnW - 8;
        int btnY = y + (h - btnH) / 2;
        return mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;
    }

    public static int checkCycleClick(double mouseX, double mouseY, int x, int y, int w, int h, int clipY, int clipH) {
        if (y < clipY || y + h > clipY + clipH) return 0;
        int cycleW = 138;
        int cycleH = 15;
        int cycleX = x + w - cycleW - 8;
        int cycleY = y + (h - cycleH) / 2;
        int arrowW = 14;

        if (mouseY >= cycleY && mouseY <= cycleY + cycleH) {
            if (mouseX >= cycleX && mouseX <= cycleX + arrowW) {
                return -1;
            }
            int rightX = cycleX + cycleW - arrowW;
            if (mouseX >= rightX && mouseX <= rightX + arrowW) {
                return 1;
            }
            int valX = cycleX + arrowW;
            int valW = cycleW - (arrowW * 2);
            if (mouseX >= valX && mouseX <= valX + valW) {
                return (mouseX < valX + valW / 2.0) ? -1 : 1;
            }
        }
        return 0;
    }

    public static int checkCounterClick(double mouseX, double mouseY, int x, int y, int w, int h, int clipY, int clipH) {
        if (y < clipY || y + h > clipY + clipH) return 0;
        int counterW = 86;
        int counterH = 16;
        int counterX = x + w - counterW - 8;
        int counterY = y + (h - counterH) / 2;
        int stepBtnW = 16;

        if (mouseY >= counterY && mouseY <= counterY + counterH) {
            if (mouseX >= counterX && mouseX <= counterX + stepBtnW) {
                return -1;
            } else if (mouseX >= counterX + counterW - stepBtnW && mouseX <= counterX + counterW) {
                return 1;
            }
        }
        return 0;
    }

    public static boolean checkButtonClick(double mouseX, double mouseY, int x, int y, int w, int h, int clipY, int clipH, int btnW) {
        if (y < clipY || y + h > clipY + clipH) return false;
        int btnH = 14;
        int btnX = x + w - btnW - 8;
        int btnY = y + (h - btnH) / 2;
        return mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;
    }

    public static boolean checkSideRowToggleClick(double mouseX, double mouseY, int x, int y, int w, int h) {
        int btnW = 36;
        int btnH = 15;
        int btnX = x + w - btnW - 4;
        int btnY = y + (h - btnH) / 2;
        return mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;
    }

    public static boolean checkSideRowCycleClick(double mouseX, double mouseY, int x, int y, int w, int h) {
        int btnW = 66;
        int btnH = 15;
        int btnX = x + w - btnW - 4;
        int btnY = y + (h - btnH) / 2;
        return mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;
    }

    public static int checkSideRowCounterClick(double mouseX, double mouseY, int x, int y, int w, int h) {
        int counterW = 74;
        int counterH = 15;
        int counterX = x + w - counterW - 4;
        int counterY = y + (h - counterH) / 2;
        int stepW = 15;
        if (mouseY >= counterY && mouseY <= counterY + counterH) {
            if (mouseX >= counterX && mouseX <= counterX + stepW) {
                return -1;
            } else if (mouseX >= counterX + counterW - stepW && mouseX <= counterX + counterW) {
                return 1;
            }
        }
        return 0;
    }
}

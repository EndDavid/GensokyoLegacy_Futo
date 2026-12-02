package dev.xkmc.l2library.base.menu.base.client;

import dev.xkmc.l2library.base.menu.base.MenuLayoutConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * Client-only half of {@link MenuLayoutConfig}: the serialized layout stays server-safe, while
 * everything naming a GUI class lives here. Fabric does not strip client members, so keeping these
 * out of the serialized config is what lets a dedicated server deserialize it (ADR 0001).
 */
public final class MenuLayoutConfigClient {

	private MenuLayoutConfigClient() {
	}

	public static ScreenRenderer of(MenuLayoutConfig layout, AbstractContainerScreen<?> gui) {
		return new ScreenRenderer(layout, gui);
	}

	public static ScreenRenderer of(MenuLayoutConfig layout, Screen gui, int x, int y, int w, int h) {
		return new ScreenRenderer(layout, gui, x, y, w, h);
	}

	public static final class ScreenRenderer {

		private final MenuLayoutConfig layout;
		private final int x, y, w, h;
		private final Screen scr;

		public ScreenRenderer(MenuLayoutConfig layout, Screen gui, int x, int y, int w, int h) {
			this.layout = layout;
			scr = gui;
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
		}

		private ScreenRenderer(MenuLayoutConfig layout, AbstractContainerScreen<?> scrIn) {
			this.layout = layout;
			x = scrIn.leftPos;
			y = scrIn.topPos;
			w = scrIn.imageWidth;
			h = scrIn.imageHeight;
			scr = scrIn;
		}

		public void draw(GuiGraphics g, String c, String s) {
			MenuLayoutConfig.Rect cr = layout.getComp(c);
			MenuLayoutConfig.Rect sr = layout.getSide(s);
			g.blit(layout.getTexture(), x + cr.x, y + cr.y, sr.x, sr.y, sr.w, sr.h);
		}

		public void draw(GuiGraphics g, String c, String s, int xoff, int yoff) {
			MenuLayoutConfig.Rect cr = layout.getComp(c);
			MenuLayoutConfig.Rect sr = layout.getSide(s);
			g.blit(layout.getTexture(), x + cr.x + xoff, y + cr.y + yoff, sr.x, sr.y, sr.w, sr.h);
		}

		public void drawBottomUp(GuiGraphics g, String c, String s, int prog, int max) {
			if (prog == 0 || max == 0)
				return;
			MenuLayoutConfig.Rect cr = layout.getComp(c);
			MenuLayoutConfig.Rect sr = layout.getSide(s);
			int dh = sr.h * prog / max;
			g.blit(layout.getTexture(), x + cr.x, y + cr.y + sr.h - dh, sr.x, sr.y + sr.h - dh, sr.w, dh);
		}

		public void drawLeftRight(GuiGraphics g, String c, String s, int prog, int max) {
			if (prog == 0 || max == 0)
				return;
			MenuLayoutConfig.Rect cr = layout.getComp(c);
			MenuLayoutConfig.Rect sr = layout.getSide(s);
			int dw = sr.w * prog / max;
			g.blit(layout.getTexture(), x + cr.x, y + cr.y, sr.x, sr.y, dw, sr.h);
		}

		public void drawLiquid(GuiGraphics g, String c, double per, int height, int sw, int sh) {
			MenuLayoutConfig.Rect cr = layout.getComp(c);
			int base = cr.y + height;
			int h = (int) Math.round(per * height);
			circularBlit(g, x + cr.x, base - h, 0, -h, cr.w, h, sw, sh);
		}

		public void start(GuiGraphics g) {
			scr.renderBackground(g);
			g.blit(layout.getTexture(), x, y, 0, 0, w, h);
		}

		private void circularBlit(GuiGraphics g, int sx, int sy, int ix, int iy, int w, int h, int iw, int ih) {
			int x0 = ix, yb = iy, x1 = w, x2 = sx;
			while (x0 < 0)
				x0 += iw;
			while (yb < ih)
				yb += ih;
			while (x1 > 0) {
				int dx = Math.min(x1, iw - x0);
				int y0 = yb, y1 = h, y2 = sy;
				while (y1 > 0) {
					int dy = Math.min(y1, ih - y0);
					g.blit(layout.getTexture(), x2, y2, x0, y0, x1, y1);
					y1 -= dy;
					y0 += dy;
					y2 += dy;
				}
				x1 -= dx;
				x0 += dx;
				x2 += dx;
			}
		}

	}

}

package com.etheller.warsmash.ios;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.iosrobovm.IOSApplication;
import com.badlogic.gdx.backends.iosrobovm.IOSApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import org.robovm.apple.foundation.NSAutoreleasePool;
import org.robovm.apple.uikit.UIApplication;
import org.robovm.apple.uikit.UIApplicationDelegateAdapter;
import org.robovm.apple.uikit.UIApplicationLaunchOptions;

/** Bootstrap of the iOS app: the UI window, then the engine inside a libGDX view. */
public class IOSLauncher extends UIApplicationDelegateAdapter {
	private IOSApplication application;

	@Override
	public boolean didFinishLaunching(final UIApplication uiApplication, final UIApplicationLaunchOptions options) {
		final IOSApplicationConfiguration config = new IOSApplicationConfiguration();
		config.orientationLandscape = true;
		config.orientationPortrait = false;
		config.useAccelerometer = false;
		config.useCompass = false;
		config.useGL30 = true;
		config.statusBarVisible = false;
		config.hideHomeIndicator = true;
		this.application = new IOSApplication(new BootScreen(), config);
		return true;
	}

	public static void main(final String[] argv) {
		final NSAutoreleasePool pool = new NSAutoreleasePool();
		UIApplication.main(argv, UIApplication.class, IOSLauncher.class);
		pool.close();
	}

	/** Stands in for the engine until the port is complete: proves the backing GL and audio stack starts. */
	static class BootScreen extends ApplicationAdapter {
		private SpriteBatch batch;
		private BitmapFont font;

		@Override
		public void create() {
			this.batch = new SpriteBatch();
			this.font = new BitmapFont();
		}

		@Override
		public void render() {
			Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
			Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
			this.batch.begin();
			this.font.draw(this.batch, "Warsmash iOS: libGDX backend running " + Gdx.graphics.getWidth() + "x"
					+ Gdx.graphics.getHeight(), 40f, Gdx.graphics.getHeight() - 40f);
			this.batch.end();
		}

		@Override
		public void dispose() {
			this.batch.dispose();
			this.font.dispose();
		}
	}
}

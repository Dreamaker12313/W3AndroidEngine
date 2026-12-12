package com.etheller.warsmash.ios;

import java.io.File;
import java.io.InputStream;
import java.nio.IntBuffer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.backends.iosrobovm.IOSApplication;
import com.badlogic.gdx.backends.iosrobovm.IOSApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.TimeUtils;
import com.etheller.warsmash.WarsmashGdxMenuScreen;
import com.etheller.warsmash.WarsmashGdxMultiScreenGame;
import com.etheller.warsmash.input.touch.ControlScheme;
import com.etheller.warsmash.input.touch.TouchInputRouter;
import com.etheller.warsmash.input.touch.TouchSettings;
import com.etheller.warsmash.units.DataTable;
import com.etheller.warsmash.units.Element;
import com.etheller.warsmash.util.StringBundle;
import com.etheller.warsmash.util.WarsmashConstants;
import com.etheller.warsmash.viewer5.AudioContext;
import com.etheller.warsmash.viewer5.AudioDestination;
import com.etheller.warsmash.viewer5.gl.ANGLEInstancedArrays;
import com.etheller.warsmash.viewer5.gl.AudioExtension;
import com.etheller.warsmash.viewer5.gl.DynamicShadowExtension;
import com.etheller.warsmash.viewer5.gl.Extensions;
import com.etheller.warsmash.viewer5.gl.WireframeExtension;

import org.robovm.apple.foundation.NSArray;
import org.robovm.apple.foundation.NSBundle;
import org.robovm.apple.foundation.NSAutoreleasePool;
import org.robovm.apple.foundation.NSFileManager;
import org.robovm.apple.foundation.NSURL;
import org.robovm.apple.foundation.NSSearchPathDirectory;
import org.robovm.apple.foundation.NSSearchPathDomainMask;
import org.robovm.apple.uikit.UIApplication;
import org.robovm.apple.uikit.UIApplicationDelegateAdapter;
import org.robovm.apple.uikit.UIApplicationLaunchOptions;

/**
 * iOS host of the engine. The launcher the other platforms use is built from their own views, so this one keeps to
 * what the game needs: a game data folder in the app's Documents directory and the engine's menu on top of it.
 */
public class IOSLauncher extends UIApplicationDelegateAdapter {
	/** The folder the player copies an unpacked Warcraft III install into, through the Files app. */
	static final String DATA_FOLDER = "W3Data";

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
		final WarsmashGdxMultiScreenGame game = new WarsmashGdxMultiScreenGame();
		this.application = new IOSApplication(game, config);
		Gdx.app.postRunnable(() -> startEngine(game));
		return true;
	}

	private void startEngine(final WarsmashGdxMultiScreenGame game) {
		try {
			final File documents = documentsDirectory();
			final File data = new File(documents, DATA_FOLDER);
			final DataTable warsmashIni = loadIni();
			pointDataSourcesAt(warsmashIni, data, engineResourcesDirectory());
			WarsmashConstants.loadConstants(warsmashIni.get("Emulator"), warsmashIni);
			installTouchInput(warsmashIni);
			loadExtensions();
			if (!data.isDirectory()) {
				game.setScreen(new MessageScreen("Copy the game data into\n"
						+ data.getAbsolutePath() + "\nthrough the Files app, then start the app again."));
				return;
			}
			game.setScreen(new WarsmashGdxMenuScreen(warsmashIni, game));
		}
		catch (final Throwable error) {
			error.printStackTrace();
			game.setScreen(new MessageScreen("The engine could not start:\n" + error));
		}
	}

	private static File documentsDirectory() {
		final NSFileManager manager = NSFileManager.getDefaultManager();
		final NSArray<NSURL> urls = manager.getURLsForDirectory(NSSearchPathDirectory.DocumentDirectory,
				NSSearchPathDomainMask.UserDomainMask);
		if (!urls.isEmpty()) {
			return new File(urls.first().getPath());
		}
		return new File(System.getProperty("user.home", "."));
	}

	/** The engine's own resources (its menus, the ini) ship inside the app bundle. */
	private static File engineResourcesDirectory() {
		final String path = NSBundle.getMainBundle().getResourcePath();
		return new File(path != null ? path : ".");
	}

	private static DataTable loadIni() throws Exception {
		final DataTable warsmashIni = new DataTable(StringBundle.EMPTY);
		try (InputStream in = Gdx.files.internal("warsmash.ini").read()) {
			warsmashIni.readTXT(in, true);
		}
		return warsmashIni;
	}

	/**
	 * The ini of every platform names a CASC install and the repository's resources folder; here the game data comes
	 * from the player's Documents folder and the engine's own files from the bundle.
	 */
	private static void pointDataSourcesAt(final DataTable warsmashIni, final File data, final File engineResources) {
		final Element sources = warsmashIni.get("DataSources");
		if (sources == null) {
			return;
		}
		sources.setField("Count", "2");
		sources.setField("Type00", "Folder");
		sources.setField("Path00", data.getAbsolutePath());
		sources.setField("Prefixes00", "");
		sources.setField("Type01", "Folder");
		sources.setField("Path01", engineResources.getAbsolutePath());
		sources.setField("Prefixes01", "");
	}

	private static void installTouchInput(final DataTable warsmashIni) {
		final Element touch = warsmashIni.get("Touch");
		TouchInputRouter.install(new TouchInputRouter(
				TouchSettings.fromIni(touch, Gdx.graphics.getDensity(), ControlScheme.TOUCH), TimeUtils::millis,
				(touch != null) && (touch.getFieldValue("ShowTouchDebug") != 0)));
	}

	private static void loadExtensions() {
		Extensions.angleInstancedArrays = new ANGLEInstancedArrays() {
			@Override
			public void glVertexAttribDivisorANGLE(final int index, final int divisor) {
				Gdx.gl30.glVertexAttribDivisor(index, divisor);
			}

			@Override
			public void glDrawElementsInstancedANGLE(final int mode, final int count, final int type,
					final int indicesOffset, final int instanceCount) {
				Gdx.gl30.glDrawElementsInstanced(mode, count, type, indicesOffset, instanceCount);
			}

			@Override
			public void glDrawArraysInstancedANGLE(final int mode, final int first, final int count,
					final int instanceCount) {
				Gdx.gl30.glDrawArraysInstanced(mode, first, count, instanceCount);
			}
		};
		Extensions.dynamicShadowExtension = new DynamicShadowExtension() {
			private final IntBuffer drawBuffers = BufferUtils.newIntBuffer(1);

			@Override
			public void glFramebufferTexture(final int target, final int attachment, final int texture,
					final int level) {
				Gdx.gl30.glFramebufferTexture2D(target, attachment, GL20.GL_TEXTURE_2D, texture, level);
			}

			@Override
			public void glDrawBuffer(final int mode) {
				this.drawBuffers.clear();
				this.drawBuffers.put(mode);
				this.drawBuffers.flip();
				Gdx.gl30.glDrawBuffers(1, this.drawBuffers);
			}
		};
		Extensions.wireframeExtension = new WireframeExtension() {
			@Override
			public void glPolygonMode(final int face, final int mode) {
			}
		};
		Extensions.audio = new AudioExtension() {
			@Override
			public long play(final Sound buffer, final float volume, final float pitch, final float x, final float y,
					final float z, final boolean is3dSound, final float maxDistance, final float refDistance,
					final boolean looping) {
				if (buffer == null) {
					return -1;
				}
				return looping ? buffer.loop(volume, pitch, 0) : buffer.play(volume, pitch, 0);
			}

			@Override
			public long playPanned(final Sound buffer, final float volume, final float pitch, final float pan,
					final boolean looping) {
				if (buffer == null) {
					return -1;
				}
				return looping ? buffer.loop(volume, pitch, pan) : buffer.play(volume, pitch, pan);
			}

			@Override
			public AudioContext createContext(final boolean world) {
				return new AudioContext(AudioContext.Listener.DO_NOTHING, new AudioDestination() {
				});
			}
		};
	}

	public static void main(final String[] argv) {
		final NSAutoreleasePool pool = new NSAutoreleasePool();
		UIApplication.main(argv, UIApplication.class, IOSLauncher.class);
		pool.close();
	}

	/** Draws a few lines of text: what is missing, or what failed before the engine took the screen. */
	static class MessageScreen implements Screen {
		private final String text;
		private SpriteBatch batch;
		private BitmapFont font;

		MessageScreen(final String text) {
			this.text = text;
		}

		@Override
		public void show() {
			this.batch = new SpriteBatch();
			this.font = new BitmapFont();
			this.font.getData().setScale(2f);
		}

		@Override
		public void render(final float delta) {
			Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
			Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
			this.batch.begin();
			this.font.draw(this.batch, this.text, 40f, Gdx.graphics.getHeight() - 80f);
			this.batch.end();
		}

		@Override
		public void resize(final int width, final int height) {
		}

		@Override
		public void pause() {
		}

		@Override
		public void resume() {
		}

		@Override
		public void hide() {
		}

		@Override
		public void dispose() {
			if (this.batch != null) {
				this.batch.dispose();
			}
			if (this.font != null) {
				this.font.dispose();
			}
		}
	}
}

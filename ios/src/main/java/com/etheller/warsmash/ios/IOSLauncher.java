package com.etheller.warsmash.ios;

import org.robovm.apple.coregraphics.CGRect;
import org.robovm.apple.foundation.NSAutoreleasePool;
import org.robovm.apple.uikit.NSTextAlignment;
import org.robovm.apple.uikit.UIApplication;
import org.robovm.apple.uikit.UIApplicationDelegateAdapter;
import org.robovm.apple.uikit.UIApplicationLaunchOptions;
import org.robovm.apple.uikit.UIColor;
import org.robovm.apple.uikit.UIFont;
import org.robovm.apple.uikit.UILabel;
import org.robovm.apple.uikit.UIScreen;
import org.robovm.apple.uikit.UIViewController;
import org.robovm.apple.uikit.UIWindow;

/** Bootstrap of the iOS app: the engine starts once the window exists. */
public class IOSLauncher extends UIApplicationDelegateAdapter {
	private UIWindow window;

	@Override
	public boolean didFinishLaunching(final UIApplication application, final UIApplicationLaunchOptions options) {
		final CGRect bounds = UIScreen.getMainScreen().getBounds();
		this.window = new UIWindow(bounds);
		final UIViewController controller = new UIViewController();
		controller.getView().setBackgroundColor(UIColor.black());

		final UILabel label = new UILabel(new CGRect(20, 200, bounds.getWidth() - 40, 120));
		label.setText("Warsmash iOS\nbuild pipeline online");
		label.setNumberOfLines(0);
		label.setTextColor(UIColor.white());
		label.setTextAlignment(NSTextAlignment.Center);
		label.setFont(UIFont.getSystemFont(22));
		controller.getView().addSubview(label);

		this.window.setRootViewController(controller);
		this.window.makeKeyAndVisible();
		return true;
	}

	public static void main(final String[] argv) {
		final NSAutoreleasePool pool = new NSAutoreleasePool();
		UIApplication.main(argv, UIApplication.class, IOSLauncher.class);
		pool.close();
	}
}

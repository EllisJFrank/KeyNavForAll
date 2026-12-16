# Key Nav For All
This app aims to provide d-pad/keypad navigation to apps that don't explicitly provide d-pad navigation.

## How to use
Once the service is enabled, open an app and hold down the trigger button (defaults to the * key) for more than 1.5 seconds, then a red focus indicator will appear. Use the d-pad to move focus, and use the center button to click. Hold the trigger button for 1.5 seconds again to disable it.

Scrolling is done via gestures, and gestures can be done by pressing the 5, 7, 8, or 9 keys.

## Gesture Providers
There are two gesture providers to pick from:
### Accessibility Service Gesture Provider
This is the preferred option, and dispatches gestures via an API built into accessibility services. If this option works, you should use this.
### Shizuku Gesture Provider
This option exists to support devices/ROMs that don't support the Accessibility Service gesture API, such as the TCL Flip 2. Gestures are dispatched via the "input" command. This option has higher latency than the accessibility gesture provider, and so is not preferred. You should try the accessibility service gesture provider first, and if that one doesn't work, then try this one.

#### Mediatek Devices and Shizuku
If you use a MediaTek device (such as the TCL Flip 2), and use the Shizuku gesture provider, you have to use v13.5.4 of Shizuku, otherwise this app will not work, due to a bug in Shizuku. They have created a patch for this bug, and hopefully versions after v13.6.0 will be compatible with Mediatek devices.

## Roadmap
Here are the features I'd like to implement:
1. Cleanup the code. It is currently a fucking mess of spaghetti and has several rather annoying bugs.
2. Implement settings via the app, so users can configure gesture provider, key mappings, etc.
3. Restructure the node-finder so that all clickable elements on screen are accessible. Currently, when you press a d-pad key, it just searches for the nearest clickable view on screen in the given direction. This results in some views being impossible to navigate to under specific conditions.
4. Find a different way to dispatch gestures over shizuku than the "input" command that has better latency
5. Implement a d-pad controlled mouse than can be activated via a configurable key whose position starts at the center of the currently focused view. This is for UI elements that require more complex interactions than simple clicks, such as sliders.
6. Possibly find a way to interact with complex UI elements (mainly sliders) without using a d-pad controlled mouse.
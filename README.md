# KeyboardDrive

Control any WPILib Java robot from a laptop keyboard.

Works with Java robot projects on WPILib 2026 (roboRIO), with any drivetrain or motor vendor.
C++, Python and LabVIEW are not supported.

> Not approved by FIRST. Check the current rules before using it at an event.

## Install
1. In VS Code run **WPILib: Manage Vendor Libraries**, then **Install new libraries (online)**.
2. Paste `https://YOUR_GITHUB_NAME.github.io/KeyboardDrive/KeyboardDrive.json`
3. Make sure **WPILib New Commands** is also installed.
4. Download `sender/KeyboardSender.java` from this repository.

## Use
```java
import frc.keyboard.Key;
import frc.keyboard.KeyboardController;
import frc.keyboard.KeyboardController.Axis;
import frc.keyboard.KeyboardController.Button;

KeyboardController kb = new KeyboardController(5800);

kb.setSpeed(0.5);                       // all axes
kb.setSpeed(Axis.RIGHT_X, 0.3);         // turning only
kb.setRamp(0.5);                        // 0 to full in half a second
kb.setSlowKey(Key.SHIFT, 0.4);          // hold for slow mode

kb.map(Button.A, Key.Z);                // move the A button
kb.mapAxis(Axis.LEFT_Y, Key.I, Key.K);  // move forward/back

kb.a().whileTrue(command);              // works like an Xbox controller
kb.key(Key.G).onTrue(command);          // any key
DoubleSupplier lift = kb.axis(Key.G, Key.T);  // G is negative, T positive
```
Tank drive: `drive.arcadeDrive(-kb.getLeftY(), -kb.getRightX())`

## Without commands (TimedRobot)
```java
public void teleopPeriodic() {
    drive.arcadeDrive(-kb.getLeftY(), -kb.getRightX());
    if (kb.getKeyPressed(Key.G)) toggleIntake();
}
```

## Run
`java KeyboardSender.java` for the simulator, or `java KeyboardSender.java 1234` with your team number.
Then click the sender window.

## Publishing a release (maintainers)
Run `./gradlew publish`, commit the `docs` folder and push.

# Built to Last

A workout app for Android that builds your plan from your equipment, schedule and goal, then helps you stick with it.
Everything stays on your phone. No account, no internet needed.

## Stage 1 (this version)
- **Onboarding:** age, sex, height, weight, experience, equipment checkboxes, training days, minutes per workout, workout time, and a goal (time-based or a target with a timeframe).
- **Plan builder:** full-body, upper/lower or mixed weeks depending on days; a habit ramp-up (sessions start at about half your time); recovery weeks (every 5th week if you're 50+); exercises rotate every 4 weeks. The plan follows workouts done, not the calendar, so missed days never skip anything.
- **Honest outlook:** typical ranges for strength, muscle or fat loss, based on research on adults over 50.
- **Workouts:** energy and soreness check-in, suggested weights, log weight and reps per set, rest timer with vibration and a beep, exercise info with a demo search link, swap an exercise (today or from now on), do exercises in any order.
- **Progression:** weight goes up when you hit the top of the rep range on every set; a lighter session after a 10+ day gap, on recovery weeks, or when the check-in says you're run down.
- **Streaks:** weekly, and forgiving: one fewer workout than planned still counts.
- **History:** every workout with its sets.

## Coming next
Reminders at your workout time, body weight and measurements, progress photos in their own album, charts, protein guidance, export and Health Connect.

## Install on your phone
1. On your phone, sign in to GitHub in Chrome and open this repository's **Releases** page.
2. Open the newest build and tap the `.apk` file to download it.
3. Open the download. If Android asks, allow Chrome to install apps.
4. If Play Protect warns that the app is unrecognized, tap **More details → Install anyway**. It's flagged because it's not from the Play Store.

New builds install over the old one and keep your data.

## For developers
Kotlin, Jetpack Compose, Room. The plan and progression rules live in `app/src/main/java/com/builttolast/app/domain` with no Android dependencies, and have unit tests. GitHub Actions builds the APK on every push.

#!/system/bin/sh
# Make com.mixiaoan.launcher the default HOME app.
# Redroid runs with SELinux disabled and a debuggable userdebug image, so the
# shell role/package commands are available to init.

wait_attempts=0
while [ "$wait_attempts" -lt 60 ]; do
    if cmd package path com.mixiaoan.launcher >/dev/null 2>&1; then
        break
    fi
    sleep 1
    wait_attempts=$((wait_attempts + 1))
done

# Give the role manager a moment to finish boot-time initialization.
sleep 2

# Replace the bundled AOSP launcher as the HOME role holder where possible.
cmd role remove-role-holder --user 0 android.app.role.HOME com.android.launcher3 >/dev/null 2>&1 || true
cmd role add-role-holder --user 0 android.app.role.HOME com.mixiaoan.launcher >/dev/null 2>&1 || true

# Also set the preferred HOME activity directly, which works even if the role
# service refuses the change.
cmd package set-home-activity --user 0 com.mixiaoan.launcher/.LauncherActivity >/dev/null 2>&1 || true

# If neither command took effect, fall back to the component-based resolver.
resolved="$(cmd package resolve-activity --brief --user 0 \
    -a android.intent.action.MAIN -c android.intent.category.HOME 2>/dev/null | tail -n 1)"
case "$resolved" in
    com.mixiaoan.launcher/*) ;;
    *)
        cmd package set-home-activity --user 0 com.mixiaoan.launcher/.LauncherActivity >/dev/null 2>&1 || true
        ;;
esac

exit 0

package hud.back;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

/**
 * Checks about once a minute that the Back service is running. The box does not
 * give added apps the startup broadcast, but a persisted job survives a restart.
 */
public class KeepOnJob extends JobService {
    private static final int ID = 1;
    private static final long EVERY_MS = 60_000;

    static void schedule(Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        scheduler.schedule(new JobInfo.Builder(ID, new ComponentName(context, KeepOnJob.class))
                .setMinimumLatency(EVERY_MS)
                .setOverrideDeadline(EVERY_MS + 15_000)
                .setPersisted(true)
                .build());
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        Enabler.ensureOn(this, () -> {
            jobFinished(params, false);
            schedule(this);
        });
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}

package id.waktu.lokal;
import android.app.job.*;
import android.content.*;
import java.util.concurrent.Future;

public class UpdateJob extends JobService {
 private Future<?> task;
 static void configure(Context c,boolean enabled){
  JobScheduler jobs=c.getSystemService(JobScheduler.class);
  if(!enabled){jobs.cancel(701);return;}
  if(jobs.getPendingJob(701)==null)jobs.schedule(new JobInfo.Builder(701,new ComponentName(c,UpdateJob.class))
   .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).setPeriodic(12*3600000L).build());
 }
 @Override public boolean onStartJob(JobParameters p){
  task=Updates.worker.submit(()->{
   if(Updates.enabled(this))Updates.check(getApplicationContext());
   getMainExecutor().execute(()->{if(task!=null&&!task.isCancelled())jobFinished(p,false);});
  });
  return true;
 }
 @Override public boolean onStopJob(JobParameters p){
  if(task!=null)task.cancel(true);
  return true;
 }
}

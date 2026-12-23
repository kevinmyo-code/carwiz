# When the server is down

Follow these steps when you get an email whose title starts with `ALARM: "Otto's server"`, or an issue titled "Otto's server is down". Otto cannot start a call without the server, because each call gets its voice keys there.

The steps come from the AWS pages at the end, read on 2026-12-22. [A practice](#practice-the-restore) ran most of the restore on the live account that day. Nobody has run the rollback there yet.

## Find what is down

1. Ask the server two questions, with its public domain in place of `<server>`:

	```
	curl -s -o /dev/null -w "%{http_code}\n" https://<server>/up
	curl -s -o /dev/null -w "%{http_code}\n" -H "Authorization: Bearer made-up" https://<server>/install
	```

	`/up` needs only the server. `/install` also needs the database, because the server looks the made-up token up before it refuses it.

2. Compare the answers with this table:

	| `/up` | `/install` | What is down | What to do |
	| --- | --- | --- | --- |
	| 200 | 401 | Nothing | Nothing. The alarm ends by itself. |
	| 200 | 500 | The database | Open `carwiz-db` in the [RDS console](https://console.aws.amazon.com/rds/), and read its status and its events. If it does not come back, [restore the database](#restore-the-database). |
	| Another answer, or none | Another answer, or none | The server | If a deploy went live just before, [roll back the server](#roll-back-the-server). If not, [deploy the same code again](aws-setup.md#deploy-the-backend), which starts a new container. |

3. If both answers are normal and other requests answer `500`, look for `ActiveRecord::Encryption::Errors::Decryption` in [the container log](aws-setup.md#how-long-the-container-log-is-kept). It means that `SECRET_KEY_BASE` is not the key that sealed the text. [Put the old key back](aws-setup.md#put-an-old-key-back) from an earlier version of `/otto/keys/SECRET_KEY_BASE`, or set [your own copy](aws-setup.md#keep-a-copy-of-the-keys-that-open-data) with `gh secret set SECRET_KEY_BASE --repo kevinmyo-code/carwiz`. Then [deploy the same code again](aws-setup.md#deploy-the-backend). Only the other key opens what the server sealed in between, so [keep it as a second key](../backend/README.md#change-secret_key_base).
4. If AWS does not let you in, the account may be closed. AWS closes a Free plan account after 6 months, or when its credits run out. It keeps the data for 90 more days, and [an upgrade to the Paid plan](https://console.aws.amazon.com/billing/home?#/freetier/upgrade) in that time opens the account again.
5. If AWS itself has a problem, [its status page](https://health.aws.amazon.com/health/status) shows it under US East (Ohio). Then you can only wait.

## Roll back the server

Lightsail keeps the latest 50 deployment versions, so an older one can start again without a build.

1. In the [Lightsail console](https://lightsail.aws.amazon.com/), choose **Containers**, then `carwiz-api`, then the **Deployments** tab.
2. Under **Deployment versions**, find the newest **Inactive** version from before the problem. Pick version 29 or a later one. Version 29 is release `v0.1.200`, the first that opens the text that [the second lock](../backend/README.md#the-second-lock) seals. An older one would send sealed text to phones, and file it as GitHub issues. If version 29 has the problem too, fix it on `dev` instead.
3. In the actions menu of that version, choose **Create new deployment**. The version brings its own keys and settings back. If a key changed since then, enter the new one. Leave `SECRET_KEY_BASE` as it is.
4. Choose **Save and deploy**, and wait until the new version is **Active**. Then ask the server the two questions again.
5. Delete the tag `backend-live`. It still names the code that failed, so the next release could skip the server deploy. Without the tag, the next release always deploys the server.

	```
	gh api -X DELETE repos/kevinmyo-code/carwiz/git/refs/tags/backend-live
	```

6. Revert or fix the change on `dev`, then [ship a release](release.md#how-a-release-ships).

The database keeps its newer schema. The older server works with it, because [a schema change must not break the code that is already running](aws-setup.md#deploy-the-backend). A local test on 2026-12-23 rolled back to `v0.1.200` after a newer server had sealed every row, and it read them all.

## Restore the database

Restore when data was deleted or damaged, or when the instance does not start. RDS builds a new instance from its backups and leaves the old one as it is. The new instance holds everything up to the time that you pick, and nothing after it.

The restored database needs the same `SECRET_KEY_BASE` that the server had when the backup was made. [The second lock](../backend/README.md#the-second-lock) seals what people said, their names, and their email addresses with it, and without it nobody can open them. So do not change that secret during a restore. If it changed since the backup, [keep the old one as a second key](../backend/README.md#change-secret_key_base).

These steps go back to any minute of the last day. For older damage, [start from a nightly copy](#start-from-a-nightly-copy) instead of items 1 and 2.

Run the commands in [AWS CloudShell](https://console.aws.amazon.com/cloudshell/) with the console set to US East (Ohio), or on the laptop.

1. Read the earliest and the latest time that you can go back to. The latest is a few minutes ago, because RDS saves the changes every 5 minutes.

	```
	aws rds describe-db-instance-automated-backups --db-instance-identifier carwiz-db \
		--query "DBInstanceAutomatedBackups[0].RestoreWindow"
	```

2. Build the new instance. Put the time just before the damage in `--restore-time`, in UTC. For the latest time, use `--use-latest-restorable-time` instead.

	```
	group=$(aws ec2 describe-security-groups --filters Name=group-name,Values=carwiz-db \
		--query "SecurityGroups[0].GroupId" --output text)
	aws rds restore-db-instance-to-point-in-time \
		--source-db-instance-identifier carwiz-db \
		--target-db-instance-identifier carwiz-db-restored \
		--restore-time 2026-12-22T14:05:00Z \
		--vpc-security-group-ids "$group" \
		--no-publicly-accessible \
		--max-allocated-storage 40 \
		--deletion-protection
	```

	Without the security group, the new instance gets the default one, and the server cannot reach the database.

3. Wait until `carwiz-db-restored` is `available`:

	```
	aws rds describe-db-instances --query "DBInstances[].[DBInstanceIdentifier,DBInstanceStatus]" --output text
	```

	Then check that it holds the data. Only the server can look inside, so compare the transaction counters that AWS keeps. Read the counter of the new instance since it started:

	```
	aws cloudwatch get-metric-statistics --namespace AWS/RDS --metric-name MaximumUsedTransactionIDs \
		--dimensions Name=DBInstanceIdentifier,Value=carwiz-db-restored --period 60 --statistics Maximum \
		--start-time 2026-12-22T15:30:00Z --end-time 2026-12-22T15:40:00Z \
		--query "sort_by(Datapoints,&Timestamp)[].[Timestamp,Maximum]" --output text
	```

	Run it again for `carwiz-db`, with the minutes around the time that you went back to. The new instance must start a little above that number.

4. Rename the old instance. The server has no database from here until the end of item 5. In the practice, two renames one after the other took 3 minutes. AWS says that a new name can take 10.

	```
	aws rds modify-db-instance --db-instance-identifier carwiz-db \
		--new-db-instance-identifier carwiz-db-old --apply-immediately
	```

5. When the command in item 3 shows `carwiz-db-old` as `available`, give the new instance the old name. Its address is then the one that the server already uses, so no secret changes.

	```
	aws rds modify-db-instance --db-instance-identifier carwiz-db-restored \
		--new-db-instance-identifier carwiz-db --apply-immediately
	```

6. When `carwiz-db` is `available`, ask the server the two questions again. The server connects again on its own.

	If a release changed the schema after the backup was made, [deploy the server again](aws-setup.md#deploy-the-backend) at once. Each start of the server makes the missing changes. Until then, the server fails where it needs them.

	If people sync their accounts, each phone must now sync from the start, so that it adds back what the backup lacks. The server makes most phones do that on its own. To reach them all, give every sync key a new id. Only the server can connect to the database, so ship a migration that runs this line, and [deploy it](aws-setup.md#deploy-the-backend). [Account sync](account-sync.md#when-the-phone-starts-over) says why.

	```
	UPDATE sync_keys SET id = gen_random_uuid();
	```

7. Delete again what users deleted after the backup was made, because the restore brought it back. Ship this migration together with the line from item 6. It deletes each install, account, call transcript, diagnostic log, and tester request that `carwiz-db-old` no longer holds. It also queues the Apple token of each of those accounts, because the old server may not have reached Apple yet. [A second revocation does no harm](../backend/README.md#apple-tokens). Set `SWAPPED_AT` to a time between items 4 and 5, when the server had no database, so that the migration keeps what people sent since.

	```ruby
	class DeleteAgainWhatUsersDeleted < ActiveRecord::Migration[8.1]
	  SWAPPED_AT = Time.utc(2026, 12, 22, 15, 10)

	  class OldDatabase < ActiveRecord::Base
	    self.abstract_class = true
	  end

	  def up
	    return unless Rails.env.production?

	    old_url = ENV.fetch("DATABASE_URL").dup
	    old_url["@carwiz-db."] = "@carwiz-db-old."
	    OldDatabase.establish_connection(old_url)

	    deleted(Install, :created_at).find_each(&:forget!)
	    Install.where(user_id: deleted(User, :created_at)).update_all(user_id: nil)
	    deleted(User, :created_at).find_each { AppleRevocation.queue(it) }
	    deleted(User, :created_at).delete_all
	    deleted(CallTranscript, :uploaded_at).delete_all
	    deleted(DiagnosticLog, :uploaded_at).delete_all
	    deleted(TesterRequest, :asked_at).delete_all
	  end

	  def deleted(model, written_at)
	    kept = OldDatabase.with_connection { it.select_values("SELECT id FROM #{model.table_name}") }
	    model.where(written_at => ...SWAPPED_AT).where.not(id: kept)
	  end
	end
	```

	If the damage itself deleted rows from one of these tables, take out the lines of that table. Otherwise the migration deletes those rows again. A local test on 2026-12-22 ran this migration on two databases with the schema of `dev` at `5a96cf59`, before the line for tester requests was added.

8. Keep `carwiz-db-old` until you are sure that nothing is missing, but [for at most 7 days](#how-far-back-the-backups-go). Only the old instance holds what was written after the time that you picked. It costs about $14 a month. To remove it, turn off its deletion protection and delete it without a final snapshot:

	```
	aws rds modify-db-instance --db-instance-identifier carwiz-db-old \
		--no-deletion-protection --apply-immediately
	aws rds delete-db-instance --db-instance-identifier carwiz-db-old \
		--skip-final-snapshot --delete-automated-backups
	```

### Start from a nightly copy

1. List the copies, and pick the newest one from before the damage:

	```
	aws rds describe-db-snapshots --db-instance-identifier carwiz-db --snapshot-type awsbackup \
		--query "sort_by(DBSnapshots,&SnapshotCreateTime)[].[SnapshotCreateTime,DBSnapshotIdentifier]" --output text
	```

2. Build the new instance from that copy, with its identifier in place of `<copy>`:

	```
	group=$(aws ec2 describe-security-groups --filters Name=group-name,Values=carwiz-db \
		--query "SecurityGroups[0].GroupId" --output text)
	aws rds restore-db-instance-from-db-snapshot \
		--db-instance-identifier carwiz-db-restored \
		--db-snapshot-identifier <copy> \
		--vpc-security-group-ids "$group" \
		--no-publicly-accessible \
		--deletion-protection
	```

3. Wait until `carwiz-db-restored` is `available`, and check that it holds the data, as in item 3 above. The counter of `carwiz-db` at the time of the copy is the one to compare with. Then set the limit that its disk may grow to, because the restore command has no option for it:

	```
	aws rds modify-db-instance --db-instance-identifier carwiz-db-restored \
		--max-allocated-storage 40 --apply-immediately
	```

4. Go on with item 4 above.

### Practice the restore

Items 1 to 3 of [Start from a nightly copy](#start-from-a-nightly-copy) also work with the name `carwiz-db-practice`, and they change nothing on the live database. Afterwards, delete the practice instance under its own name, with the commands of item 8 above. It costs less than a cent for each quarter of an hour. RDS removes the instance's backup some time after the instance, so check an hour later that this lists only copies of `carwiz-db`:

```
aws rds describe-db-snapshots \
	--query "DBSnapshots[].[DBInstanceIdentifier,SnapshotType,SnapshotCreateTime,Status]" --output text
```

The practice on 2026-12-22 started from the copy of 11:29 UTC:

- The new instance was up in 3 minutes and `available` in 7. RDS made a first backup of it in between.
- It started without an error. Its counter began at 9,259, and `carwiz-db` had stood at 9,251 in the minute of the copy.
- After item 3, its settings were the same as those of `carwiz-db`.
- The practice instance took a new name and its old one back in 3 minutes. That is about how long the server has no database in items 4 and 5.
- The practice instance was gone 2 minutes after the delete command. Its backup was still listed after 4 minutes, and no longer after 39.

The practice did not look inside the tables, and it did not connect the server to the new instance.

## How far back the backups go

| Who saves it | How far back | What you can go back to |
| --- | --- | --- |
| RDS | 1 day | Any minute |
| AWS Backup, in the stack `otto-nightly-copies` from `infra/nightly-copies.yaml` | 7 days | The copy of each night, saved between 11:00 and 12:00 UTC |

RDS keeps 1 day, because the AWS Free plan refuses more. The Free plan includes AWS Backup. The nightly copies have run since 2026-12-22. To set them up again, follow [Turn on the nightly copies](#turn-on-the-nightly-copies).

- **Cost.** Nothing, while all backups together stay under 20 GB, the size of the database's disk. Each copy holds only what changed since the one before it.
- **Time.** AWS Backup does not start a copy during RDS's own daily backup or weekly maintenance, or in the hour before them. RDS puts both between 03:00 and 11:00 UTC, so the copies start at 11:00. On the live database, the daily backup runs between 06:46 and 07:16 UTC. Like that backup, a copy can pause the database for a few seconds, or for minutes when the database is large.
- **Privacy.** [The privacy policy](privacy-policy.md#what-our-server-keeps) says that what a user deletes is gone from every copy within 8 days. AWS Backup deletes each copy after 7 days, or up to 8 hours later. So keep no other copy for more than 7 days.
- **When a copy is missed.** After 36 hours without a finished copy, Kevin gets an email whose title starts with `ALARM: "Otto's nightly copy"`. Otto still works then. The first command lists the jobs of the last 30 days. The second shows why one failed, or what it waits for:

	```
	aws backup list-backup-jobs --by-backup-vault-name otto-nightly-copies \
		--query "BackupJobs[].[CreationDate,State,BackupJobId]" --output text
	aws backup describe-backup-job --backup-job-id <job> --query "[State,StatusMessage]" --output text
	```

Before a risky change, save a copy yourself. RDS keeps it until you delete it, so delete it within 7 days.

```
aws rds create-db-snapshot --db-instance-identifier carwiz-db --db-snapshot-identifier before-<change>
```

After an upgrade to the Paid plan, RDS can keep 7 days itself, and then you can go back to any minute of them. The change does not interrupt the database.

```
aws rds modify-db-instance --db-instance-identifier carwiz-db --backup-retention-period 7 --apply-immediately
```

### Turn on the nightly copies

[Turn on the alarm on AWS](#turn-on-the-alarm-on-aws) first, because the copies use its email address. Run the commands on the laptop, in the folder of this repository, after `export AWS_PROFILE=carwiz AWS_REGION=us-east-2`.

1. Deploy the template:

	```
	topic=$(aws cloudformation describe-stack-resource --stack-name otto-server-alarm \
		--logical-resource-id Emails --query StackResourceDetail.PhysicalResourceId --output text)
	aws cloudformation deploy --stack-name otto-nightly-copies --template-file infra/nightly-copies.yaml \
		--capabilities CAPABILITY_IAM --parameter-overrides AlertTopic="$topic"
	```

2. Save the first copy now. Kevin can get one `ALARM` email before it is finished, so tell Kevin first.

	```
	database=$(aws rds describe-db-instances --db-instance-identifier carwiz-db \
		--query "DBInstances[0].DBInstanceArn" --output text)
	role=$(aws iam list-roles --query "Roles[?starts_with(RoleName, 'otto-nightly-copies')].Arn" --output text)
	aws backup start-backup-job --backup-vault-name otto-nightly-copies --lifecycle DeleteAfterDays=7 \
		--resource-arn "$database" --iam-role-arn "$role"
	```

3. Run the `describe-backup-job` command above until the state is `COMPLETED`. A copy that you start close to RDS's own backup stays `CREATED` until that is over.

## How the alarms work

Two alarms ask the server the `/install` question above. Anything but a 401 counts as down.

The alarm on AWS has run since 2026-12-22. Step 3 of [Turn on the alarm on AWS](#turn-on-the-alarm-on-aws) shows whether it still runs.

| | On AWS | On GitHub |
| --- | --- | --- |
| What it is | The stack `otto-server-alarm`, from `infra/server-alarm.yaml` | The `uptime` workflow, which runs `tools/uptime/watch_server.py` |
| When it asks | Every minute | When GitHub starts the workflow, often only twice a day |
| When it raises the alarm | After 5 wrong answers in a row | After 5 wrong answers within 4 minutes |
| How it tells Kevin | An email whose title starts with `ALARM: "Otto's server"` | An issue titled "Otto's server is down", which GitHub emails |
| When the server works again | An email whose title starts with `OK: "Otto's server"` | It closes the issue, and GitHub emails that too |
| What it costs | Nothing, within AWS's free monthly allowances | Nothing in a public repository, and $0.002 a run in a private one |

The alarm on AWS is the fast one. It runs in the server's own region, `us-east-2`, because [the account allows no other](aws-setup.md#the-project-region-lock). When nothing asks the server any more, Kevin gets an email whose title starts with `INSUFFICIENT_DATA: "Otto's server"`.

The alarm on GitHub looks from outside AWS. It is the only one left when the whole region is down, or when AWS closes the account. It is slow, because GitHub drops most scheduled runs. Its schedule asks for a run every 15 minutes. In a count of 636 public workflows from the week of 2026-11-28, 86% ran 3 times a day or less, whatever their schedule asked for. Here, GitHub started none of the first 10 runs on 2026-12-22. This command counts the runs that it did start:

```
gh api "repos/kevinmyo-code/carwiz/actions/runs?event=schedule" --jq .total_count
```

GitHub also turns a schedule off after 60 days without activity in a public repository.

### Turn on the alarm on AWS

1. Deploy the template from the laptop. Put the server's address after `Server=`, with `https://` in front and no slash at the end.

	```
	aws cloudformation deploy --profile carwiz --region us-east-2 \
	  --stack-name otto-server-alarm --template-file infra/server-alarm.yaml \
	  --capabilities CAPABILITY_IAM \
	  --parameter-overrides AlertEmail=<your email> Server=https://<server>
	```

2. Within 2 days, open the link in the email from AWS Notifications and press **Confirm Subscription**. No alarm reaches you before that, even when step 3 says `OK`.
3. Check that the alarm says `OK`:

	```
	aws cloudwatch describe-alarms --profile carwiz --region us-east-2 \
	  --alarm-names "Otto's server" --query "MetricAlarms[].StateValue" --output text
	```

### Test an alarm

The emails of a test can pass for a real outage, so tell Kevin before you start one.

- On AWS, this command sends the real alarm email. CloudWatch then puts the true state back, often within seconds, and sends the `OK` email.

	```
	aws cloudwatch set-alarm-state --profile carwiz --region us-east-2 \
	  --alarm-name "Otto's server" --state-value ALARM --state-reason "Only a test"
	```

- On GitHub, this command opens an issue titled "Only a test of the server alarm" and closes it at once. GitHub sends about three emails for it.

	```
	gh workflow run uptime.yml --repo kevinmyo-code/carwiz -f drill=true
	```

Sources:

- Deployment versions: https://docs.aws.amazon.com/lightsail/latest/userguide/amazon-lightsail-container-services-deployment-versions.html
- Point-in-time restore: https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_PIT.html and https://docs.aws.amazon.com/cli/latest/reference/rds/restore-db-instance-to-point-in-time.html
- Renaming an instance: https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_RenameInstance.html
- Backup retention: https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_WorkingWithAutomatedBackups.BackupRetention.html
- The end of the Free plan: https://docs.aws.amazon.com/awsaccountbilling/latest/aboutv2/free-tier-plans.html
- AWS Backup on the Free plan: https://docs.aws.amazon.com/accounts/latest/reference/supported-services-sign-up-new.html
- Nightly copies of RDS, and the free 20 GB that they share with RDS's own backups: https://docs.aws.amazon.com/aws-backup/latest/devguide/rds-backup.html
- When an old copy is deleted: https://docs.aws.amazon.com/aws-backup/latest/devguide/deleting-backups.html
- Why a copy does not start near RDS's own backup, and what the alarm counts: https://docs.aws.amazon.com/aws-backup/latest/devguide/cloudwatch.html
- The hours of RDS's own backup and maintenance: https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_UpgradeDBInstance.Maintenance.html
- The pause while a copy starts: https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_CreateSnapshot.html
- Restore from a copy: https://docs.aws.amazon.com/cli/latest/reference/rds/restore-db-instance-from-db-snapshot.html
- Scheduled workflows: https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#schedule
- The count of scheduled workflows, by a company that sells another scheduler: https://runwisp.com/blog/github-actions-cron-every-5-minutes/
- Test an alarm on AWS: https://docs.aws.amazon.com/AmazonCloudWatch/latest/APIReference/API_SetAlarmState.html
- Free allowances of the alarm on AWS: https://aws.amazon.com/lambda/pricing/, https://aws.amazon.com/cloudwatch/pricing/, and https://aws.amazon.com/sns/faqs/
- Price of a run: https://docs.github.com/en/billing/reference/actions-runner-pricing

# When the server is down

Follow these steps when the alarm opens an issue titled "Otto's server is down". Otto cannot start a call without the server, because each call gets its voice keys there.

The steps come from the AWS pages at the end, read on 2026-12-22. Nobody has run the rollback or the restore on the live account yet.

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
	| 200 | 401 | Nothing | Wait for the alarm to close the issue. |
	| 200 | 500 | The database | Open `carwiz-db` in the [RDS console](https://console.aws.amazon.com/rds/), and read its status and its events. If it does not come back, [restore the database](#restore-the-database). |
	| Another answer, or none | Another answer, or none | The server | If a deploy went live just before, [roll back the server](#roll-back-the-server). If not, [deploy the same code again](aws-setup.md#deploy-the-backend), which starts a new container. |

3. If AWS does not let you in, the account may be closed. AWS closes a Free plan account after 6 months, or when its credits run out. It keeps the data for 90 more days, and [an upgrade to the Paid plan](https://console.aws.amazon.com/billing/home?#/freetier/upgrade) in that time opens the account again.
4. If AWS itself has a problem, [its status page](https://health.aws.amazon.com/health/status) shows it under US East (Ohio). Then you can only wait.

## Roll back the server

Lightsail keeps the latest 50 deployment versions, so an older one can start again without a build.

1. In the [Lightsail console](https://lightsail.aws.amazon.com/), choose **Containers**, then `carwiz-api`, then the **Deployments** tab.
2. Under **Deployment versions**, find the newest **Inactive** version from before the problem.
3. In the actions menu of that version, choose **Create new deployment**. The version brings its own keys and settings back. If a key changed since then, enter the new one.
4. Choose **Save and deploy**, and wait until the new version is **Active**. Then ask the server the two questions again.
5. Delete the tag `backend-live`. It still names the code that failed, so the next release could skip the server deploy. Without the tag, the next release always deploys the server.

	```
	gh api -X DELETE repos/kevinmyo-code/carwiz/git/refs/tags/backend-live
	```

6. Revert or fix the change on `dev`, then [ship a release](release.md#how-a-release-ships).

The database keeps its newer schema. The older server works with it, because [a schema change must not break the code that is already running](aws-setup.md#deploy-the-backend). A local test on 2026-12-22 ran the server of release `v0.1.93` on the schema of `dev` at `238fbc0`. The server started and registered an install.

## Restore the database

Restore when data was deleted or damaged, or when the instance does not start. RDS builds a new instance from its backups and leaves the old one as it is. The new instance holds everything up to the time that you pick, and nothing after it.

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

4. Rename the old instance. The server has no database from here until the end of item 5. AWS says that a new name works after about 10 minutes.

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
7. Keep `carwiz-db-old` until you are sure that nothing is missing. Only the old instance holds what was written after the time that you picked. It costs about $14 a month. To remove it, turn off its deletion protection and delete it.

## How far back the backups go

RDS keeps 1 day of backups, because the AWS Free plan refuses more. After the upgrade to the Paid plan, keep 7 days. The change does not interrupt the database.

```
aws rds modify-db-instance --db-instance-identifier carwiz-db --backup-retention-period 7 --apply-immediately
```

Until then, take a snapshot before a risky change. RDS keeps a snapshot until you delete it.

```
aws rds create-db-snapshot --db-instance-identifier carwiz-db --db-snapshot-identifier before-<change>
```

## How the alarm works

- The `uptime` workflow runs `tools/uptime/watch_server.py` every 15 minutes. GitHub can start a scheduled run late, or skip one.
- The script sends the `/install` question above, and anything but a 401 counts as down. It asks up to 5 times over 4 minutes, so a short interruption raises no alarm.
- When the server stays down, the script opens one issue with the label `outage` and assigns it to the repository's owner, so GitHub notifies them. When the server works again, the script comments on its issue and closes it.
- When the script itself fails, its run is red, and GitHub emails the person who last changed the schedule.
- GitHub turns a schedule off after 60 days without activity in a public repository.
- The runs are free while the repository is public. In a private repository, about 2,900 runs a month at $0.002 each cost about $6 a month.

To test that the alarm reaches you, start a drill. It opens an issue titled "Only a test of the server alarm" and closes it at once. GitHub sends about three emails for it, so tell Kevin before you start one:

```
gh workflow run uptime.yml --repo kevinmyo-code/carwiz -f drill=true
```

Sources:

- Deployment versions: https://docs.aws.amazon.com/lightsail/latest/userguide/amazon-lightsail-container-services-deployment-versions.html
- Point-in-time restore: https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_PIT.html and https://docs.aws.amazon.com/cli/latest/reference/rds/restore-db-instance-to-point-in-time.html
- Renaming an instance: https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_RenameInstance.html
- Backup retention: https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_WorkingWithAutomatedBackups.BackupRetention.html
- The end of the Free plan: https://docs.aws.amazon.com/awsaccountbilling/latest/aboutv2/free-tier-plans.html
- Scheduled workflows: https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#schedule
- Price of a run: https://docs.github.com/en/billing/reference/actions-runner-pricing

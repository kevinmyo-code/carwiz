# Set up AWS for the carwiz backend

Follow this checklist in the AWS console to get an account ready for the Rails backend. It covers the account, sign-in, billing alarms, the Lightsail container service, the RDS database, the deploy role for GitHub Actions, and, for Checkpoint 3, the S3 bucket.

On 2026-12-12 an agent created the resources of steps 4 to 7 with the AWS CLI, at Kevin's request. [What exists](#what-exists) lists them. The console steps below stay as the way to rebuild the account.

The choices come from "Decided" in [the open decisions](open-decisions.md): Rails on a Lightsail container service with the Micro power, Postgres on RDS `db.t4g.micro` Single-AZ with encryption at rest, S3 for receipt photos, and region `us-east-2`. Each step was checked against the AWS page that it links, read on 2026-12-11. Console labels change, so trust the linked page over this one when they differ.

Commit none of the values that you collect. Passwords and keys go only into GitHub secrets or a password manager. [Each release copies the GitHub secrets to AWS](#every-key-has-a-copy-in-aws). The AWS account ID is not a secret, but it stays out of the repository. [What to hand back](#what-to-hand-back) lists them.

## What exists

This is the state on 2026-12-12. The Lightsail, VPC, and RDS resources are in `us-east-2`. Budgets, Cost Anomaly Detection, and IAM are global.

| Step | Resource | State |
| --- | --- | --- |
| 3 | IAM Identity Center | Skipped for now. See step 3. |
| 4 | Budget `carwiz-monthly` | $40 a month, with email alerts at 50%, 80%, and 100%. |
| 4 | Cost anomaly monitor | Daily email subscription with a $5 threshold. |
| 5 | Lightsail container service `carwiz-api` | Micro, scale 1. The backend is deployed. The first deploy ran on 2026-12-12 from `master` with `deploy-backend`, and `GET /up` returns 200. The private path test deployment is inactive. |
| 6 | Lightsail VPC peering | On. The Lightsail CIDR is `172.26.0.0/16`, and the default VPC is `172.31.0.0/16`. |
| 6 | Security group `carwiz-db` | Allows port 5432 from `172.26.0.0/16` only. |
| 6 | RDS instance `carwiz-db` | PostgreSQL 18.3, `db.t4g.micro`, gp3 20 GiB with autoscaling to 40 GiB, Single-AZ, not public, encrypted, deletion protection on, 1-day backups and [a nightly copy](server-down.md#how-far-back-the-backups-go), database `carwiz_production`. |
| 7 | IAM OIDC provider for GitHub, and role `carwiz-github-deploy` | The inline policy from step 7, scoped to the `us-east-2` container service. Since 2026-12-23, also the policy from the stack `otto-key-vault`, which lets the role save [the copies of the keys](#every-key-has-a-copy-in-aws). |
| 8 | S3 bucket | Not created. It waits for Checkpoint 3. |

[The private path test](#test-the-private-path) passed on 2026-12-12, so the database stays private. The `DATABASE_URL` secret is set, with `?sslmode=require`. Every value that the deploy workflow reads is set.

## What it costs

Prices are for US East (Ohio), in USD, for a 730-hour month. The rates come from the AWS price list files that [the running costs](recommendations/running-costs.md) cite. On 2026-12-12 those files listed the same rates for US East (Ohio) and US East (N. Virginia) for the Lightsail Micro power, `db.t4g.micro`, gp3 storage, public IPv4, and S3. The free backup storage is not in those files.

| Resource | When | Monthly cost |
| --- | --- | --- |
| Lightsail container service, Micro, scale 1 | Now | $10.00 |
| RDS `db.t4g.micro` Single-AZ, $0.016 an hour | Now | $11.68 |
| RDS storage, 20 GB of gp3 at $0.115 per GB-month | Now | $2.30 |
| RDS backups, up to 20 GB | Now | $0.00 |
| Public IPv4 address on RDS, only if step 6 fails | Only if needed. The test passed on 2026-12-12. | $3.65 |
| S3 bucket at 10 users | Checkpoint 3 | $0.03 |
| The deploy role, Budgets, Cost Anomaly Detection, and Free Tier alerts | Now | $0.00 |
| [The copies of the keys](#every-key-has-a-copy-in-aws) in Parameter Store | Now | $0.00 |
| IAM Identity Center, Single-Region instance | At the upgrade to the Paid plan | $0.00 |

The total is $23.98 a month, or $27.63 if the database must be public. The private path test passed on 2026-12-12, so carwiz pays $23.98. Credits pay the bill until they run out or expire. On 2026-12-12 the account showed $140 of credits remaining, which expire on 2027-06-12. Credits change, so read the balance again in step 1. At $23.98 a month, $140 lasts about 5.8 months. On the Free plan, the account closes when the credits run out, so upgrade to the Paid plan before then. See step 1.

## 1. Find out what account you have

LEGION's AWS setup of 2026-12-07 told you to create an AWS account. If you did, use that account. If you did not, sign up at aws.amazon.com with an email address that only you read.

1. Sign in to the console.
2. Open [AWS CloudShell](https://console.aws.amazon.com/cloudshell/) from the console toolbar, and run this command:

	```
	aws freetier get-account-plan-state
	```

3. Read `accountPlanType`. `FREE` is the Free plan and `PAID` is the Paid plan. The output also gives the credits left and the date the plan expires.
4. Open the **Credits** page of the [Billing and Cost Management console](https://console.aws.amazon.com/billing/). Note the credit balance and the expiry date.
5. Check whether the console shows **Projects** and offers **Activate advanced features**. If it does, the account uses the sign-up experience that AWS launched in 2026.

What the answers mean:

- **Free plan.** Lightsail, RDS, and S3 work on the Free plan, and credits pay for them. The Free plan ends after 6 months or when the credits run out. Then AWS closes the account and deletes everything after 90 days. Upgrade to the Paid plan before the backend has real users. After an upgrade, the remaining credits apply to later bills until they expire. The Free Tier FAQ gives two expiry dates. Its general answer says the credits expire 6 months after the account was created, and its answer on upgrading says 12 months. Trust the expiry date on the **Credits** page.
- **Paid plan.** AWS charges standard prices for usage beyond the credits. The budget in step 4 is your alarm.
- **Advanced features.** AWS lists more than one Region as an advanced feature of the 2026 sign-up experience. Activation costs nothing and cannot be undone, and you cannot go back to the Free plan afterward. Do not activate it to reach another Region. Use the project's home Region instead. See [the project Region lock](#the-project-region-lock).

Earn the activity credits that you want before step 3, because step 3 creates an AWS Organization. A Free plan account that joins an organization moves to the Paid plan. It also stops earning activity credits. The IAM Identity Center guide says that the Free Tier credits "expire immediately". The Free Tier FAQ says that on an upgrade, the remaining credits "apply to future AWS bills until they expire". The two pages disagree, and nobody has tested which one is right.

Sources:

- Plans and upgrade: https://docs.aws.amazon.com/awsaccountbilling/latest/aboutv2/free-tier-plans.html
- Free Tier FAQ, including credits, organizations, and advanced features: https://aws.amazon.com/free/faqs/
- Plan state from the CLI: https://docs.aws.amazon.com/cli/latest/reference/freetier/get-account-plan-state.html
- Services on each plan: https://aws.amazon.com/free/compute/ and https://aws.amazon.com/free/
- The 2026 sign-up experience: https://aws.amazon.com/about-aws/whats-new/2026/09/New-AWS-Builder-Experience/

### The project Region lock

The carwiz account was made with the 2026 sign-up experience, inside a project whose home Region is `us-east-2`. A service control policy on that project denies almost every call to another Region. On 2026-12-12, `ec2:DescribeVpcs` and `rds:DescribeDBInstances` were denied in `us-east-1` and allowed in `us-east-2`. On 2026-12-22, `cloudformation:DescribeStacks` was denied in `us-west-2`. AWS publishes [the policy](https://docs.aws.amazon.com/accounts/latest/reference/scps-and-rcps-for-projects.html). It leaves a short list of services open in `us-east-1` and `us-west-2`, such as Bedrock inference and CloudShell. carwiz therefore deploys everything to `us-east-2`.

To check a Region on a new account, run these two commands in CloudShell. An explicit deny from a service control policy means that the project blocks the Region.

```
aws ec2 describe-vpcs --region <region>
aws rds describe-db-instances --region <region>
```

## 2. Protect the root user

The root user can close the account. Use it only for the few tasks that need it.

1. Sign in as the root user.
2. Open **Security credentials** from the account menu.
3. Assign an MFA device. AWS recommends a passkey or a security key. An authenticator app also works. AWS requires root MFA within 14 days of the first sign-in.
4. Create no access keys for the root user.
5. Open the **Account** page. Find **IAM user and role access to Billing information**, and activate it. Without it, the admin user from step 3 cannot see the bill, even with `AdministratorAccess`.
6. Sign the AWS CLI in with your console sign-in and a named profile. The command needs AWS CLI 2.32.0 or later. It gives the CLI short-lived credentials for up to 12 hours, so no access key sits on the laptop.

	```
	aws login --profile <profile>
	```

7. Pass `--profile <profile>` to each later `aws` command, or set `AWS_PROFILE`.

Step 3 is skipped for now, so `aws login` is the way to sign in until the upgrade to the Paid plan. After step 3, sign in through the AWS access portal instead.

Cost: $0.

Sources:

- Root MFA: https://docs.aws.amazon.com/IAM/latest/UserGuide/enable-mfa-for-root.html
- Billing access for IAM users and roles: https://docs.aws.amazon.com/awsaccountbilling/latest/aboutv2/control-access-billing.html
- `aws login`: https://docs.aws.amazon.com/signin/latest/userguide/command-line-sign-in.html

## 3. Make an admin user in IAM Identity Center, at the upgrade

This step was skipped on 2026-12-12. It creates an AWS Organization, and a Free plan account that joins an organization moves to the Paid plan and may lose its credits ($140 on 2026-12-12). Do this step when you upgrade to the Paid plan, before the backend has real users. Until then, sign in with `aws login`, as step 2 says.

Identity Center signs you in with short-lived credentials, so no access key sits on the laptop. An account instance cannot give access to AWS accounts, so you need an organization instance. On a standalone account, the enable flow offers it first. It creates an AWS Organization with your account as the management account. Read the warning at the end of step 1 first.

If you followed LEGION's setup, Identity Center is already on in `us-east-2`. Step 3 of `docs/aws-setup.md` in `kevinmyo-code/legion` at `d5d0cd8` enables it there. Keep it there. An organization has Identity Center in one Region only, and that Region does not limit where carwiz's resources live. Skip to the user steps.

1. Open the [IAM Identity Center console](https://console.aws.amazon.com/singlesignon) in `us-east-2`.
2. If the console offers **Instance configuration**, choose **Single-Region instance**. **Multi-Region instance** and **Custom instance** create a customer managed KMS key, and AWS KMS charges for it.
3. Choose **Enable**. On the **Enable IAM Identity Center with AWS Organizations** page, choose **Enable**.
4. Under **Users**, add yourself with your name and email. Accept the invite, and set up MFA when it asks.
5. Under **Permission sets**, create a permission set from the predefined `AdministratorAccess` policy.
6. Under **AWS accounts**, select your account, choose **Assign users or groups**, and assign your user with that permission set.
7. Note the **AWS access portal URL** from the dashboard. Sign out of the root user, and sign in through the portal from now on.

Cost: $0 with a Single-Region instance. IAM Identity Center has no extra charge. The organization may void the Free Tier credits, as step 1 warns.

Sources:

- Enable Identity Center, with the Free plan warning: https://docs.aws.amazon.com/singlesignon/latest/userguide/get-set-up-for-idc.html
- Organization and account instances: https://docs.aws.amazon.com/singlesignon/latest/userguide/identity-center-instances.html
- Price: https://aws.amazon.com/iam/identity-center/faqs/

## 4. Set the billing alarms

Set these before you create anything that costs money.

### Budget of $40 a month

1. In the [Billing and Cost Management console](https://console.aws.amazon.com/costmanagement/), open **Budgets** and choose **Create budget**.
2. Choose **Customize (advanced)**, then **Cost budget**.
3. Set the period to **Monthly**, the renewal to recurring, and a fixed budgeted amount of $40.
4. Under **Budget scope**, add a **Charge type** filter that leaves out **Credit** and **Refund**. Without it, credits cancel the cost, and no alert comes while they pay the bill.
5. Add three alert thresholds on **Actual** cost: 50%, 80%, and 100% of the budgeted amount. Send each one to your email.
6. AWS Budgets sends a verification email to a new address. Open its link while signed in to this account. An unverified address gets no alerts.
7. Create the budget.

Cost: $0. AWS charges only for action-enabled budgets past the first two, and this budget has no actions.

### Cost Anomaly Detection

1. In the same console, open **Cost Anomaly Detection** and the **Cost monitors** tab.
2. If an **AWS services** monitor is already listed, open its alert subscription and check the email address. AWS sets one up for new Cost Explorer customers, with a daily email.
3. If no monitor is listed, choose **Create monitor**. Choose **Managed by AWS** and the **AWS services** dimension.
4. Create a subscription with **Daily summaries** to your email, and an absolute threshold of $5.

Cost: $0.

### Free Tier alerts

1. Open **Billing preferences** and edit **Alert preferences**.
2. Select **Receive AWS Free Tier alerts** and check the email address.

These alerts email you at 85% of a service's Free Tier limit. On the Free plan, AWS also emails you about the credit balance and the end of the plan.

Cost: $0.

### Spend limit, if your account offers one

On the Paid plan, the 2026 sign-up experience lets you set a monthly spend limit for a project, from $20. When the project reaches it, AWS pauses the project and stops its resources until the next month. That takes the backend down. Set it above the $40 budget, or leave it off. Kevin decides.

Sources:

- Budgets: https://docs.aws.amazon.com/cost-management/latest/userguide/budgets-create.html
- Budget email recipients: https://docs.aws.amazon.com/cost-management/latest/userguide/budgets-email-recipients.html
- Budgets price: https://aws.amazon.com/aws-cost-management/aws-budgets/pricing/
- Cost Anomaly Detection: https://docs.aws.amazon.com/cost-management/latest/userguide/getting-started-ad.html
- Cost Anomaly Detection default setup: https://aws.amazon.com/aws-cost-management/aws-cost-anomaly-detection/faqs/
- Free Tier alerts: https://docs.aws.amazon.com/awsaccountbilling/latest/aboutv2/tracking-free-tier-usage.html
- Spend limits: https://aws.amazon.com/free/faqs/

## 5. Create the Lightsail container service

1. Open the [Lightsail console](https://lightsail.aws.amazon.com/) and choose **Containers**, then **Create container service**.
2. Choose **Change AWS Region** and pick Ohio, `us-east-2`.
3. Choose the **Micro** power, with 1 GB of memory and 0.25 vCPU, and a scale of 1.
4. Skip the deployment. The image comes from GitHub Actions later.
5. Name the service `carwiz-api`. The name is part of the public URL.
6. Choose **Create container service**. The status goes from **Pending** to **Ready**.
7. Note the public domain on the service page. It has the form `https://carwiz-api.<id>.us-east-2.cs.amazonlightsail.com`.
8. In CloudShell, read the service ARN. The deploy role in step 7 needs it.

	```
	aws lightsail get-container-services --service-name carwiz-api --region us-east-2 --query "containerServices[0].arn" --output text
	```

Cost: $10.00 a month. AWS charges for the service while it exists, even when it is disabled or has no deployment. Delete it to stop the charge. The service includes 500 GB of data transfer out each month. The Paid plan has a 90-day Lightsail trial. The trial page names only instance plans, so expect the container service to bill from the first day.

Sources:

- Container services, pricing, and domains: https://docs.aws.amazon.com/lightsail/latest/userguide/amazon-lightsail-container-services.html
- Create a container service: https://docs.aws.amazon.com/lightsail/latest/userguide/amazon-lightsail-creating-container-services.html
- Container FAQ: https://docs.aws.amazon.com/lightsail/latest/userguide/amazon-lightsail-faq-containers.html
- Price: https://aws.amazon.com/lightsail/pricing/
- Lightsail trial: https://aws.amazon.com/free/containers/

## 6. Create the RDS database and reach it privately

### Can the container reach RDS without a public address?

Yes, through Lightsail VPC peering. The test below passed on 2026-12-12. The Lightsail guide peers "your resources in Lightsail" with the default VPC and names RDS as the example. No AWS page names container services. One re:Post answer reports that it works, but the page refused automated reads, so only a search summary of it was seen. On a rebuild, run [the private path test](#test-the-private-path) again.

If the test fails, make the database public. That adds a public IPv4 address at $0.005 an hour, or $3.65 a month. Lightsail documents no fixed outbound address for a container service. The security group must then allow port 5432 from anywhere, and only the password and TLS protect the database.

Sources:

- VPC peering: https://docs.aws.amazon.com/lightsail/latest/userguide/lightsail-how-to-set-up-vpc-peering-with-aws-resources.html
- The Lightsail subnet CIDR, for instances and databases: https://aws.amazon.com/blogs/compute/amazon-lightsail-database-tips-and-tricks/
- The re:Post answer: https://repost.aws/questions/QUz4umdQk5QuqWoXR25Cf1FA/how-do-i-enable-an-app-in-a-lightsail-container-service-to-connect-to-an-rds-instance
- Public IPv4 price, which covers RDS: https://aws.amazon.com/vpc/pricing/

### Turn on VPC peering

1. In the [VPC console](https://console.aws.amazon.com/vpc/) in `us-east-2`, open **Your VPCs**. Check that one VPC shows **Default VPC: Yes**. If none does, choose **Actions**, then **Create default VPC**.
2. In the Lightsail console, open the account menu, choose **Account**, then the **Advanced** tab.
3. Turn on VPC peering for Ohio, `us-east-2`.
4. In the VPC console, open **Peering connections**, and open the new connection. It shows two IPv4 CIDRs, the **Requester CIDR** and the **Accepter CIDR**. One of them matches the default VPC's CIDR on **Your VPCs**, which is `172.31.0.0/16` unless you changed it. Note the other one. That is the Lightsail CIDR. No AWS page says which side Lightsail is, so pick it by ruling out the default VPC's range. An AWS blog post gives `172.26.0.0/16` for Lightsail, so use that as a cross-check. On 2026-12-12 the carwiz account showed `172.26.0.0/16` for Lightsail and `172.31.0.0/16` for the default VPC.

Cost: $0.

### Create the database

1. Open the [RDS console](https://console.aws.amazon.com/rds/) in `us-east-2`. Choose **Databases**, then **Create database**, then **Standard create**.
2. Choose **PostgreSQL** and the newest version that the console offers. An old major version can later add Extended Support charges. On 2026-12-12 that version was 18.3.
3. Under **Templates**, choose **Dev/Test**. The **Production** template preselects Multi-AZ and io1 storage, which cost more.
4. Under **Availability and durability**, choose **Single DB instance**.
5. Name the instance `carwiz-db`.
6. Under **Credential settings**, choose **Self managed**. Clear **Auto generate a password**, and enter a password of 32 letters and digits. Keep it in your password manager. **Managed in AWS Secrets Manager** adds a charge.
7. Under **Instance configuration**, choose the burstable classes and `db.t4g.micro`.
8. Under **Storage**, choose gp3 and 20 GiB. If you keep storage autoscaling on, set the maximum to 40 GiB.
9. Under **Connectivity**, choose **Don't connect to an EC2 compute resource**, the default VPC, and the default DB subnet group.
10. Set **Public access** to **No**.
11. Under **VPC security group**, choose **Create new** and name it `carwiz-db`.
12. Under **Monitoring**, leave **Enhanced Monitoring** off.
13. Under **Additional configuration**, set the initial database name to `carwiz_production`. Set backup retention to 1 day on the Free plan. The Free plan refuses 7 days with `FreeTierRestrictionError`. After the upgrade to the Paid plan, [change the retention to 7 days](server-down.md#how-far-back-the-backups-go).
14. Check that **Enable encryption** is selected with the default `aws/rds` key. Encryption can only be set when the database is created.
15. Turn on deletion protection.
16. Choose **Create database**. When the status is **Available**, note the endpoint from the **Connectivity and security** tab.

Cost: $11.68 for the instance and $2.30 for 20 GB of storage, so $13.98 a month. Backup storage is free up to the provisioned storage, 20 GB here.

### Let Lightsail in

1. In the VPC console, open **Security groups** and select `carwiz-db`.
2. Edit the inbound rules. Delete any rule that the console added for your own IP address.
3. Add a rule of type **PostgreSQL**, port 5432, with the Lightsail CIDR from the peering connection as the source.

### Test the private path

The test passed on 2026-12-12, before the backend's first deploy. Run it again on a rebuild. It needs no password.

1. In the Lightsail console, open `carwiz-api` and create a deployment.
2. Add one container named `dbcheck` with the image `public.ecr.aws/docker/library/postgres:17-alpine`.
3. Set the launch command to `sh`, `-c`, and `pg_isready -h <RDS endpoint> -p 5432; sleep 3600`. The 2026-12-12 test gave the command as the JSON list `["sh", "-c", "pg_isready -h <RDS endpoint> -p 5432; sleep 3600"]`.
4. Add no public endpoint, and save and deploy.
5. Open the container's logs. `accepting connections` means the private path works. `no response` means it does not. On 2026-12-12 the log showed `accepting connections` 5 times.
6. Leave the deployment in place. The next backend deploy replaces it, and it costs nothing beyond the $10.00 for the service.

If the test fails, check the inbound rule against the Lightsail CIDR first. If it still fails, modify the database to **Public access: Yes**, and change the inbound rule source to `0.0.0.0/0`. `DATABASE_URL` already ends in `?sslmode=require`.

Sources:

- Create a DB instance: https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_CreateDBInstance.html
- Encryption: https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/Overview.Encryption.html
- Backups and the free backup allowance: https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_WorkingWithAutomatedBackups.html
- Price: the price list file `rds/USD/current/rds-postgresql-ondemand.json` under `https://b0.p.awsstatic.com/pricing/2.0/meteredUnitMaps/`, and https://aws.amazon.com/rds/postgresql/pricing/

## 7. Make the deploy role for GitHub Actions

GitHub Actions deploys with a short-lived OIDC token, so no AWS key is stored in GitHub. The Lightsail actions are ordinary AWS API calls, so an OIDC role can make them. Do this step after step 5, because the policy names the container service's ARN.

The trust policy below lets only the `master` branch deploy, and the deploy workflow runs only on `master`. Whether a push to `master` deploys by itself is Kevin's decision. Until then, the workflow runs only by hand. GitHub Free allows environments only in public repositories, so the trust policy uses the branch, not an environment.

GitHub gives a repository created after 2026-07-15 an immutable subject claim, which holds the numeric owner and repository IDs. The carwiz repository uses it, so the `sub` value below has the IDs in it. The old form, `repo:kevinmyo-code/carwiz:ref:refs/heads/master`, never matches, and the deploy fails with an `sts:AssumeRoleWithWebIdentity` error. To check the value, run `gh api repos/kevinmyo-code/carwiz/actions/oidc/customization/sub` and read `sub_claim_prefix`.

1. In the [IAM console](https://console.aws.amazon.com/iam/), open **Identity providers**. If `token.actions.githubusercontent.com` is already listed, open it and check that its audiences include `sts.amazonaws.com`, then skip to item 3. LEGION's setup may have created it in this account, and an account holds one provider for each URL. Otherwise, choose **Add provider**.
2. Choose **OpenID Connect**. Set the provider URL to `https://token.actions.githubusercontent.com` and the audience to `sts.amazonaws.com`. Choose **Add provider**.
3. Open **Roles** and choose **Create role**. Choose **Custom trust policy** and paste this policy, with your account ID:

	```json
	{
		"Version": "2012-10-17",
		"Statement": [
			{
				"Effect": "Allow",
				"Principal": {
					"Federated": "arn:aws:iam::<account-id>:oidc-provider/token.actions.githubusercontent.com"
				},
				"Action": "sts:AssumeRoleWithWebIdentity",
				"Condition": {
					"StringEquals": {
						"token.actions.githubusercontent.com:aud": "sts.amazonaws.com",
						"token.actions.githubusercontent.com:sub": "repo:kevinmyo-code@230399411/carwiz@1492095470:ref:refs/heads/master"
					}
				}
			}
		]
	}
	```

4. Attach no managed policy. Name the role `carwiz-github-deploy` and create it.
5. On the role, add an inline policy with this JSON. Use the ARN from step 5.

	```json
	{
		"Version": "2012-10-17",
		"Statement": [
			{
				"Sid": "ReadServiceAndLogIn",
				"Effect": "Allow",
				"Action": [
					"lightsail:GetContainerServices",
					"lightsail:GetContainerImages",
					"lightsail:GetContainerServiceDeployments",
					"lightsail:GetContainerLog",
					"lightsail:CreateContainerServiceRegistryLogin"
				],
				"Resource": "*"
			},
			{
				"Sid": "DeployCarwizApi",
				"Effect": "Allow",
				"Action": [
					"lightsail:RegisterContainerImage",
					"lightsail:CreateContainerServiceDeployment"
				],
				"Resource": "<container service ARN>"
			}
		]
	}
	```

6. Note the role ARN.

The action list comes from the Lightsail entry in the Service Authorization Reference. The five read and login actions take no resource, so they need `"*"`. `aws lightsail push-container-image` runs the `lightsailctl` plugin, and its v1.0.8 source calls only `CreateContainerServiceRegistryLogin` and `RegisterContainerImage`. It also asks `GetContainerAPIMetadata` for a newer version, and a refusal there is not an error. No real deploy has run yet. If one fails with `AccessDenied`, the error names the missing action.

Cost: $0.

Sources:

- GitHub OIDC with AWS: https://docs.github.com/en/actions/how-tos/secure-your-work/security-harden-deployments/oidc-in-aws
- Immutable subject claims: https://docs.github.com/en/actions/reference/security/oidc
- Create an OIDC provider in IAM: https://docs.aws.amazon.com/IAM/latest/UserGuide/id_roles_providers_create_oidc.html
- Lightsail actions and the `ContainerService` ARN: https://docs.aws.amazon.com/service-authorization/latest/reference/list_amazonlightsail.html
- Pushing images: https://docs.aws.amazon.com/lightsail/latest/userguide/amazon-lightsail-pushing-container-images.html
- GitHub environments on GitHub Free: https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/manage-environments

## 8. Create the S3 bucket for Checkpoint 3

Do this step when Checkpoint 3 starts, not before. The phone uploads receipt photos straight to S3 with a presigned URL from Rails Active Storage.

1. Open the [S3 console](https://console.aws.amazon.com/s3/) in `us-east-2`. Choose **General purpose buckets**, then **Create bucket**.
2. Name the bucket `carwiz-receipts-` followed by a random suffix. Put nothing private in the name, because it appears in every URL.
3. Keep the defaults: **Bucket owner enforced**, all four **Block Public Access** settings on, and SSE-S3 encryption. Leave versioning off.
4. Create the bucket.

Rails needs AWS credentials to sign the URLs. A presigned URL can do only what its signer may do. Lightsail documents no way to give a container an IAM role, so Rails uses one IAM user with an access key, limited to this bucket.

1. In the IAM console, create a user named `carwiz-rails-s3` with no console access.
2. Add this inline policy, with your bucket name:

	```json
	{
		"Version": "2012-10-17",
		"Statement": [
			{
				"Effect": "Allow",
				"Action": ["s3:PutObject", "s3:GetObject", "s3:DeleteObject"],
				"Resource": "arn:aws:s3:::<bucket name>/*"
			},
			{
				"Effect": "Allow",
				"Action": "s3:ListBucket",
				"Resource": "arn:aws:s3:::<bucket name>"
			}
		]
	}
	```

3. Create an access key for an application that runs outside AWS. Put the key ID and the secret straight into GitHub secrets. Do not save them anywhere else.

The phone is not a browser, so the bucket needs no CORS rule.

Cost: about $0.03 a month at 10 users. See [the running costs](recommendations/running-costs.md#s3-for-receipts-and-logbook-files).

Sources:

- Create a bucket: https://docs.aws.amazon.com/AmazonS3/latest/userguide/create-bucket-overview.html
- Presigned uploads: https://docs.aws.amazon.com/AmazonS3/latest/userguide/PresignedUrlUploadObject.html
- Price: https://aws.amazon.com/s3/pricing/

## What to hand back

Send the values marked "Tell the agent" in chat. Set each secret yourself, so that it never passes through a chat:

```
gh variable set AWS_REGION --repo kevinmyo-code/carwiz --body us-east-2
gh variable set LIGHTSAIL_SERVICE_NAME --repo kevinmyo-code/carwiz --body carwiz-api
gh secret set AWS_DEPLOY_ROLE_ARN --repo kevinmyo-code/carwiz
gh secret set DATABASE_URL --repo kevinmyo-code/carwiz
openssl rand -hex 64 | gh secret set SECRET_KEY_BASE --repo kevinmyo-code/carwiz
openssl rand -hex 32 | gh secret set VIN_HASH_KEY --repo kevinmyo-code/carwiz
gh secret set GEMINI_API_KEY --repo kevinmyo-code/carwiz
openssl rand -hex 32 | tee /dev/stderr | gh secret set FEEDBACK_READ_KEY --repo kevinmyo-code/carwiz
openssl rand -hex 32 | gh secret set SYNC_KEY_SECRET --repo kevinmyo-code/carwiz
```

`gh secret set` asks for the value, so it stays out of the shell history. The `SECRET_KEY_BASE`, `VIN_HASH_KEY`, and `SYNC_KEY_SECRET` lines make a new random key and pipe it in, so nobody sees it. The `FEEDBACK_READ_KEY` line also prints its key once, to your terminal, because you need it on your laptop too. Set `SECRET_KEY_BASE` once and keep it: [the second lock](../backend/README.md#the-second-lock) seals what people said, their names, and their email addresses with it, and losing it loses them for good. To change it, [keep the old one as a second key](../backend/README.md#change-secret_key_base). Set `VIN_HASH_KEY` once and keep it: a new key gives every car a new hash, so a deeper look stored under the old key is not reused. Set `SYNC_KEY_SECRET` once and keep it too: the backend wraps each user's sync key with it, and no phone can sync those accounts with another secret. The deploy workflow reads these nine names. All but `FEEDBACK_READ_KEY` and `SYNC_KEY_SECRET` were set on 2026-12-12. The backend stopped reading `DAILY_TURN_LIMIT` on 2026-12-21, when the Gemini relay went, so `gh variable delete DAILY_TURN_LIMIT --repo kevinmyo-code/carwiz` removes a value nothing uses. Run a line again only to change its value, and never run the `SECRET_KEY_BASE` or the `SYNC_KEY_SECRET` line again.

`FEEDBACK_READ_KEY` is optional. It is the admin key for `GET /feedback`, which Kevin ruled on 2026-12-13, in #200, is the way to read feedback, and for `GET /call_transcripts`, which is how he reads uploaded call transcripts, ruled on 2026-12-13 in #202. Put the value its line printed in `local.properties` on your laptop as `FEEDBACK_READ_KEY=<key>`, for `tools/feedback/read_feedback.py`. Without the secret, the deploy sets no key and `GET /feedback` answers `404` to everyone. See [read the feedback](../backend/README.md#read-the-feedback).

At Checkpoint 3, set the S3 values the same way:

```
gh variable set S3_BUCKET --repo kevinmyo-code/carwiz --body <bucket name>
gh secret set RAILS_S3_ACCESS_KEY_ID --repo kevinmyo-code/carwiz
gh secret set RAILS_S3_SECRET_ACCESS_KEY --repo kevinmyo-code/carwiz
```

| Value | Step | Where it goes |
| --- | --- | --- |
| Plan type, credit balance, credit expiry, and whether the account has Projects | 1 | Tell the agent. It updates [the running costs](recommendations/running-costs.md). |
| AWS account ID | 1 | Tell the agent. It is not a secret. It appears inside ARNs. |
| AWS access portal URL | 3 | Keep it. Nothing in the repository needs it. Step 3 is skipped for now, so there is no URL yet. |
| Region, `us-east-2` | 5 | Variable `AWS_REGION`. |
| Container service name, `carwiz-api` | 5 | Variable `LIGHTSAIL_SERVICE_NAME`. |
| Container service public domain | 5 | Tell the agent. The app calls the backend at this URL. |
| Container service ARN | 5 | Only in the deploy role's policy. |
| Lightsail CIDR of the peering connection | 6 | Keep it. It goes only in the `carwiz-db` security group. |
| Result of the private path test | 6 | Tell the agent: `accepting connections`, or public access was needed. On 2026-12-12 it was `accepting connections`. |
| RDS endpoint | 6 | Only inside `DATABASE_URL`. |
| RDS master password | 6 | Secret `DATABASE_URL`, as `postgres://postgres:<password>@<endpoint>:5432/carwiz_production?sslmode=require`. RDS for PostgreSQL 18 requires TLS by default. |
| Deploy role ARN | 7 | Secret `AWS_DEPLOY_ROLE_ARN`. |
| Rails secret key base, from `openssl rand -hex 64` | Backend | Secret `SECRET_KEY_BASE`. Production has no encrypted credentials file. Keep it, because [the second lock](../backend/README.md#the-second-lock) opens only with it. |
| VIN hash key, from `openssl rand -hex 32` | Backend | Secret `VIN_HASH_KEY`. Rails keys each stored VIN hash with it. |
| Gemini API key | Google AI Studio | Secret `GEMINI_API_KEY`. The consult falls back to it when Anthropic refuses the request or the deploy has no Anthropic key. See [consults](../backend/README.md#consults). |
| Anthropic API key for the consult, from a workspace of its own with a spend limit | [Direct voice](direct-voice.md#the-deeper-look-on-anthropic) | Secret `ANTHROPIC_CONSULT_API_KEY`. Optional for the deploy. Without it, every consult goes to `gemini-4-neon`. |
| Feedback read key, from `openssl rand -hex 32` | Backend | Secret `FEEDBACK_READ_KEY`, and `local.properties` on Kevin's laptop. Optional. |
| A fine-grained GitHub token with Issues and Administration read and write on the feedback repository only, and that repository as `owner/name` | [Feedback issues](../backend/README.md#feedback-issues) | Secret `FEEDBACK_ISSUES_TOKEN` and variable `FEEDBACK_ISSUES_REPO`. Optional. Set both or neither. |
| Sync key secret, from `openssl rand -hex 32` | Backend | Secret `SYNC_KEY_SECRET`. Optional for the deploy, but [account sync](account-sync.md#set-it-up) needs it. |
| Cartesia API key | [Direct voice](direct-voice.md#set-it-up) | Secret `CARTESIA_API_KEY`. Optional for the deploy, but every call needs it. |
| The access key of the `otto-voice-keys` IAM user, for Claude Haiku 4.5 on Bedrock, which stands in on a call when Anthropic is away and writes the notes after it | [Direct voice](direct-voice.md#amazon-bedrock) | Secrets `BEDROCK_TOKEN_ACCESS_KEY_ID` and `BEDROCK_TOKEN_SECRET_ACCESS_KEY`. Optional for the deploy. |
| The key with which the backend signs in to Anthropic, for the Claude Haiku 5.5 tokens of phones | [Direct voice](direct-voice.md#claude-haiku-55-on-anthropic) | Secret `ANTHROPIC_PHONE_SIGN_IN`, which `tools/setup/anthropic_sign_in.py` saves. Optional for the deploy. |
| Direct voice talk minutes for each install each day, 30 when unset | [Direct voice limits](direct-voice.md#limits), approved by Kevin on 2026-12-18 | Variable `DAILY_TALK_MINUTES`. Optional. |
| Estimated spend for each install each month, in cents, 300 when unset | [Direct voice limits](direct-voice.md#limits) | Variable `MONTHLY_SPEND_CAP_CENTS`. Optional. |
| The builds that phones must or should update to | [Make people update](release.md#make-people-update) | Variables `ANDROID_MINIMUM_BUILD`, `ANDROID_RECOMMENDED_BUILD`, `IOS_MINIMUM_BUILD`, `IOS_RECOMMENDED_BUILD`, and `IOS_STORE_URL`. Optional. |
| The JSON key of the `otto-play-integrity` service account | [The app check](app-check.md#set-up-android) | Secret `PLAY_INTEGRITY_SERVICE_ACCOUNT`. Optional. |
| Apple Team ID | [The app check](app-check.md#set-up-the-iphone) | Secret `APPLE_TEAM_ID`. Optional for the deploy. TestFlight needs it too. |
| The id and the `.p8` file of the Sign in with Apple key | [The accounts plan](proposals/accounts.md#what-only-kevin-can-set-up) | Secrets `APPLE_SIGN_IN_KEY_ID` and `APPLE_SIGN_IN_KEY`. Optional for the deploy, but Apple sign-in needs them. |
| The UTC date from which new installs must pass the app check | [The app check](app-check.md#refuse-phones-that-have-not-passed) | Variable `APP_CHECK_ENFORCED_FROM`. Optional, and off when unset. |
| S3 bucket name | 8 | Variable `S3_BUCKET`. Checkpoint 3. |
| S3 access key ID and secret | 8 | Secrets `RAILS_S3_ACCESS_KEY_ID` and `RAILS_S3_SECRET_ACCESS_KEY`. Checkpoint 3. |

The master user is `postgres` unless you changed it in step 6.

### Every key has a copy in AWS

GitHub never shows a secret again after you set it, and it keeps no older value. So each release saves a copy of every secret that a workflow reads in [Parameter Store](https://us-east-2.console.aws.amazon.com/systems-manager/parameters/?region=us-east-2), which encrypts it and costs nothing. The `save-keys` workflow does this on each merge to `master`.

- You still set a key in GitHub. The server and the builds read GitHub, never Parameter Store.
- GitHub can write the copies and cannot read them. An administrator of the AWS account can read all of them, so [keep MFA on](#2-protect-the-root-user).
- Each key is an entry named `/otto/keys/<name of the secret>`. An entry holds at most 4,096 characters. A longer key, such as `ANDROID_UPLOAD_KEYSTORE_BASE64`, is saved in parts whose names end in `-part-1-of-2` and `-part-2-of-2`. Join them in that order, with nothing between them.
- Parameter Store keeps the last 100 versions of an entry. Each release adds a version, even when the key did not change. At one release a day, the oldest version is about three months old.
- An entry stays when you delete its secret in GitHub. Old parts also stay when a key gets longer or shorter, so use the entries with the newest date.
- A secret that no workflow reads has no copy. `RAILS_S3_ACCESS_KEY_ID` is one until the backend uses the bucket.
- When a workflow reads a new secret, add that secret to the list in `save-keys.yml`. The workflow self-test fails until you do.

#### Turn the copies on

Kevin did this on 2026-12-23, and release `v0.1.215` saved the first copies. A new AWS account needs it again. Run it in PowerShell on the laptop. It lets the deploy role from step 7 write the copies.

```
irm https://raw.githubusercontent.com/kevinmyo-code/carwiz/dev/infra/key-vault.yaml -OutFile $env:TEMP\key-vault.yaml
aws cloudformation deploy --profile carwiz --region us-east-2 --stack-name otto-key-vault --template-file $env:TEMP\key-vault.yaml --capabilities CAPABILITY_NAMED_IAM
```

The last line that it prints is `Successfully created/updated stack - otto-key-vault`. The next release then saves the copies. To save them between two releases, run `gh workflow run save-keys.yml --repo kevinmyo-code/carwiz --ref master`. AWS accepts only a run on `master`.

Without this step, `save-keys` fails on each release and names every key with `AccessDeniedException`. The release goes on, because `save-keys` is a workflow of its own.

#### Look up a key

In the browser, open [Parameter Store](https://us-east-2.console.aws.amazon.com/systems-manager/parameters/?region=us-east-2), choose the key, and show its decrypted value. The **History** tab has the older versions.

On the laptop, this command copies a key to the clipboard and does not show it:

```
aws ssm get-parameter --profile carwiz --region us-east-2 --name /otto/keys/CARTESIA_API_KEY --with-decryption --query Parameter.Value --output text | clip
```

In Git Bash, put `MSYS_NO_PATHCONV=1` in front of `aws`. Git Bash otherwise turns a name that starts with a slash into a Windows path.

#### Put an old key back

Use Git Bash for these steps.

1. Find out when the secret last changed in GitHub.

	```
	gh secret list --repo kevinmyo-code/carwiz
	```

2. List the saved versions with their dates, and pick the newest one from before that change. The command shows no key.

	```
	MSYS_NO_PATHCONV=1 aws ssm get-parameter-history --profile carwiz --region us-east-2 --name /otto/keys/CARTESIA_API_KEY --query "Parameters[].[Version, LastModifiedDate]" --output table
	```

3. Set that version in GitHub again. This example uses version 12.

	```
	key=$(MSYS_NO_PATHCONV=1 aws ssm get-parameter --profile carwiz --region us-east-2 --name /otto/keys/CARTESIA_API_KEY:12 --with-decryption --query Parameter.Value --output text | tr -d '\r')
	[ -n "$key" ] && printf '%s' "$key" | gh secret set CARTESIA_API_KEY --repo kevinmyo-code/carwiz
	```

	`gh` says that it set the secret. If AWS finds no such version, `gh` does not run, and GitHub keeps the key that it has.

4. If the server uses the key, [deploy the backend](#deploy-the-backend).

#### See who read a key

AWS logs each read for 90 days. Open the [CloudTrail event history](https://us-east-2.console.aws.amazon.com/cloudtrailv2/home?region=us-east-2#/events), choose **Event source** as the lookup attribute, and enter `ssm.amazonaws.com`. A read is an event whose name starts with `GetParameter`. A save is `PutParameter`.

Sources:

- What a standard entry costs: https://aws.amazon.com/systems-manager/pricing/
- Its size limit: https://docs.aws.amazon.com/systems-manager/latest/userguide/parameter-store-advanced-parameters.html
- Its 100 versions: https://docs.aws.amazon.com/systems-manager/latest/userguide/sysman-paramstore-versions.html
- The key that encrypts it, `aws/ssm`, which every role of the account may use through Parameter Store: https://docs.aws.amazon.com/systems-manager/latest/userguide/sysman-paramstore-access.html
- The log: https://docs.aws.amazon.com/systems-manager/latest/userguide/monitoring-cloudtrail-logs.html

### Keep a copy of the keys that open data

Two keys open data that nothing else opens, so keep a copy of them outside AWS and GitHub too. `SYNC_KEY_SECRET` opens the sync key of each account. `SECRET_KEY_BASE` opens what people said, their names, and their email addresses, which [the second lock](../backend/README.md#the-second-lock) seals. The running server has each one that is set, so copy them from there into your password manager:

1. On the laptop, sign in to AWS with `aws login --profile carwiz`, as [step 2](#2-protect-the-root-user) says.
2. Copy the first key to the clipboard. The command does not show it.

	```
	aws lightsail get-container-service-deployments --service-name carwiz-api --profile carwiz --region us-east-2 --query "deployments[?state=='ACTIVE'].containers.backend.environment.SECRET_KEY_BASE | [0]" --output text | clip
	```

3. Paste it into a new entry in the password manager, and name the entry after the secret.
4. Do steps 2 and 3 again with `SYNC_KEY_SECRET` in the command. If the clipboard holds `None`, that secret is not set yet, so do this again once it is.
5. Copy any other text, so that the key leaves the clipboard. If Windows keeps a clipboard history, press the Windows key and V, and delete the key there too.

Never put a key into a chat, an issue, or a file in this repository.

## Deploy the backend

The `deploy-backend` workflow builds `backend/Dockerfile`, pushes the image to the Lightsail service, deploys it, and waits for the deployment to become active. It runs on `master` only, because the deploy role trusts only `master`. The `release` workflow runs it on each release that changes `backend/`, as [the release guide](release.md#how-a-release-ships) says. Start it by hand for the first deploy, or to deploy again without a release.

1. Set the values from [What to hand back](#what-to-hand-back), and pass the private path test in step 6.
2. Merge `dev` into `master` by pull request. A run uses the workflow file and the backend code on the branch that you pick, so `master` must hold both.
3. Start the workflow on `master`, and watch it:

	```
	gh workflow run deploy-backend.yml --repo kevinmyo-code/carwiz --ref master
	gh run watch --repo kevinmyo-code/carwiz
	```

	In the browser, open **Actions**, choose **deploy-backend**, choose **Run workflow**, and pick `master`.

A good run is green. Its last step prints `Deployment <n> is ACTIVE.`, calls `/up` on the public domain, and prints `Deployment <n> is live at <public domain>`.

A run fails in these cases:

- The run is not on `master`, or a secret or variable is missing. The first step fails and names each missing value.
- The deployment ends `FAILED`. Lightsail keeps the previous deployment serving. Anyone can read the run, and the container log shows which cars people ask about, so the run prints the command that reads the log. Run that command on the laptop, signed in as [step 2](#2-protect-the-root-user) says.
- The deployment is not active after 20 minutes.

The container runs `bin/rails db:prepare` before the server starts, so each deploy brings the database schema up to date first. A failed schema change stops the container, and the deployment fails. The previous deployment keeps serving while the new container starts, so a schema change must not break the code that is already running. Add a column in one deploy, and remove the old one in a later deploy.

The health check calls `/up` every 20 seconds and allows 5 failures in a row, so the container has about 100 seconds to update the schema and boot.

When a deployment goes live and the server then breaks, [roll back the server](server-down.md#roll-back-the-server).

### How long the container log is kept

Kevin ruled on 2026-12-13, in #186, that the server request logs hold no IP address and that the container logs are kept for 7 days. The backend logs no IP address. See [the backend readme](../backend/README.md#request-logs).

Lightsail sets the retention, and nothing in this repository or the console changes it. Checked on 2026-12-13:

- The Lightsail user guide says: "The latest three days of log entries are stored before the oldest ones are replaced by the newest entries."
- The Lightsail quota table lists "Container service logs storage days" at 4, marked not adjustable: "The maximum number of days that container service logs are stored."
- A container in a Lightsail deployment takes only an image, a command, environment variables, and ports. It has no log setting, so Lightsail cannot send the log to CloudWatch Logs.

So Lightsail keeps 3 to 4 days of the container log, never 7. That meets a 7-day ceiling. It does not keep a full 7 days.

If Kevin wants a full 7 days, the cheapest way found is a copy in CloudWatch Logs, where retention can be set to 7 days. This is a proposal. Nothing is built. It needs these parts:

1. A log group with 7-day retention, made once:

	```
	aws logs create-log-group --log-group-name /carwiz/backend --region us-east-2
	aws logs put-retention-policy --log-group-name /carwiz/backend --retention-in-days 7 --region us-east-2
	```

2. A scheduled GitHub Actions workflow that runs at least once a day. It reads the log since its last run with `aws lightsail get-container-log --start-time`, and writes the events with `aws logs put-log-events`.
3. The deploy role, or a second role, allowed `lightsail:GetContainerLog`, `logs:CreateLogStream`, and `logs:PutLogEvents` on that group. The deploy role trusts only `master`, and a scheduled run uses the default branch.

At today's log volume, the cost is likely nothing, because the CloudWatch free tier covers the first 5 GB ingested each month (see [the running costs](recommendations/running-costs.md)). This is an estimate. A run that misses more than 3 days loses the entries in between.

Sources:

- Push an image: https://docs.aws.amazon.com/cli/latest/reference/lightsail/push-container-image.html
- Create a deployment and its health check fields: https://docs.aws.amazon.com/cli/latest/reference/lightsail/create-container-service-deployment.html
- Deployment states: https://docs.aws.amazon.com/cli/latest/reference/lightsail/get-container-service-deployments.html
- Container logs: https://docs.aws.amazon.com/cli/latest/reference/lightsail/get-container-log.html
- Container log retention: https://docs.aws.amazon.com/lightsail/latest/userguide/amazon-lightsail-viewing-container-service-container-logs.html and the "Container service logs storage days" quota at https://docs.aws.amazon.com/general/latest/gr/lightsail.html
- The fields of a container: https://docs.aws.amazon.com/lightsail/2016-11-28/api-reference/API_Container.html
- Log group retention: https://docs.aws.amazon.com/cli/latest/reference/logs/put-retention-policy.html
- Failed deployments keep the previous one: https://docs.aws.amazon.com/lightsail/latest/userguide/amazon-lightsail-container-services-deployments.html
- The `lightsailctl` plugin: https://docs.aws.amazon.com/lightsail/latest/userguide/amazon-lightsail-install-software.html and https://github.com/aws/lightsailctl
- Manual runs: https://docs.github.com/en/actions/how-tos/manage-workflow-runs/manually-run-a-workflow

output "instance_id" {
  description = "Jenkins EC2 instance ID."
  value       = aws_instance.jenkins.id
}

output "private_ip" {
  description = "Private IP address of the Jenkins host."
  value       = aws_instance.jenkins.private_ip
}

output "instance_arn" {
  description = "Jenkins EC2 instance ARN."
  value       = aws_instance.jenkins.arn
}

output "security_group_id" {
  description = "Jenkins security group ID."
  value       = aws_security_group.jenkins.id
}

output "iam_role_arn" {
  description = "Jenkins IAM role ARN."
  value       = aws_iam_role.jenkins.arn
}

output "instance_profile_name" {
  description = "Jenkins EC2 instance profile name."
  value       = aws_iam_instance_profile.jenkins.name
}

output "artifact_bucket_name" {
  description = "S3 bucket storing CodeDeploy deployment artifacts."
  value       = aws_s3_bucket.artifacts.id
}

output "artifact_bucket_arn" {
  description = "ARN of the deployment artifact bucket."
  value       = aws_s3_bucket.artifacts.arn
}

output "codedeploy_application_name" {
  description = "CodeDeploy application name."
  value       = aws_codedeploy_app.application.name
}

output "codedeploy_deployment_group_name" {
  description = "CodeDeploy deployment group name."
  value       = aws_codedeploy_deployment_group.application.deployment_group_name
}
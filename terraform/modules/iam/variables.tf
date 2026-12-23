variable "project_name" {
  description = "Project identifier used for IAM resource naming."
  type        = string
}

variable "environment" {
  description = "Deployment environment."
  type        = string
}

variable "ecr_repository_arn" {
  description = "ARN of the ECR repository the EC2 instances can pull images from."
  type        = string
}

variable "application_secret_arn" {
  description = "ARN of the Secrets Manager secret containing application configuration."
  type        = string
}

variable "deployment_artifact_bucket_arn" {
  description = "S3 bucket ARN containing CodeDeploy deployment bundles."
  type        = string
}
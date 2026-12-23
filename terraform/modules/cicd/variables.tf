variable "project_name" {
  description = "Project identifier used for resource naming."
  type        = string
}

variable "environment" {
  description = "Deployment environment."
  type        = string
}

variable "vpc_id" {
  description = "VPC where the Jenkins instance will run."
  type        = string
}

variable "subnet_id" {
  description = "Private subnet for the Jenkins instance."
  type        = string
}

variable "ecr_repository_arn" {
  description = "ECR repository Jenkins is permitted to publish images to."
  type        = string
}

variable "instance_type" {
  description = "EC2 instance type for the Jenkins host."
  type        = string
  default     = "t3.xlarge"
}

variable "root_volume_size" {
  description = "Encrypted root EBS volume size in GiB."
  type        = number
  default     = 80
}

variable "autoscaling_group_name" {
  description = "Application Auto Scaling Group managed by CodeDeploy."
  type        = string
}

variable "target_group_name" {
  description = "Application Load Balancer target group name."
  type        = string
}

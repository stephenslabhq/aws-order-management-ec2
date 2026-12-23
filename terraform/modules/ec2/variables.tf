variable "project_name" {
  description = "Project identifier used for resource naming."
  type        = string
}

variable "environment" {
  description = "Deployment environment."
  type        = string
}

variable "aws_region" {
  description = "AWS region where EC2 instances will run."
  type        = string
}

variable "instance_type" {
  description = "EC2 instance type."
  type        = string
  default     = "t3.medium"
}

variable "subnet_ids" {
  description = "Private application subnet IDs across Availability Zones."
  type        = list(string)

  validation {
    condition     = length(var.subnet_ids) >= 2
    error_message = "At least two private application subnets are required."
  }
}

variable "security_group_id" {
  description = "Security group assigned to application instances."
  type        = string
}

variable "instance_profile_name" {
  description = "IAM instance profile attached to EC2 instances."
  type        = string
}

variable "target_group_arn" {
  description = "ALB target group to register EC2 instances with."
  type        = string
}

variable "min_size" {
  description = "Minimum number of instances in the Auto Scaling Group."
  type        = number
  default     = 2
}

variable "desired_capacity" {
  description = "Desired number of instances in the Auto Scaling Group."
  type        = number
  default     = 2
}

variable "max_size" {
  description = "Maximum number of instances in the Auto Scaling Group."
  type        = number
  default     = 4
}

variable "health_check_grace_period" {
  description = "Time in seconds before health checks begin after instance launch."
  type        = number
  default     = 600
}

variable "root_volume_size" {
  description = "Encrypted root EBS volume size in GiB."
  type        = number
  default     = 20
}
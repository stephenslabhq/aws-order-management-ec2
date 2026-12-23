variable "project_name" {
  description = "Project identifier used for resource naming."
  type        = string
}

variable "environment" {
  description = "Deployment environment."
  type        = string
}

variable "vpc_id" {
  description = "VPC where the ALB and target group will operate."
  type        = string
}

variable "public_subnet_ids" {
  description = "Public subnet IDs across multiple Availability Zones."
  type        = list(string)
}

variable "security_group_id" {
  description = "Security group assigned to the ALB."
  type        = string
}
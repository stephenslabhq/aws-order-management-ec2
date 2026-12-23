variable "project_name" {
  description = "Project identifier used for resource naming and tagging."
  type        = string
  default     = "aws-order-management-ec2"
}

variable "aws_region" {
  description = "AWS region for the Terraform state bucket."
  type        = string
  default     = "eu-west-2"
}

variable "project_name" {
  description = "Project identifier used for AWS resource naming."
  type        = string
  default     = "aws-order-management-ec2"
}

variable "environment" {
  description = "Deployment environment."
  type        = string
  default     = "dev"
}

variable "aws_region" {
  description = "AWS region for the deployment."
  type        = string
  default     = "eu-west-2"
}

variable "vpc_cidr" {
  description = "CIDR range allocated to the Dev VPC."
  type        = string
  default     = "10.30.0.0/16"
}

variable "availability_zones" {
  description = "Availability Zones used by the Dev environment."
  type        = list(string)
  default     = ["eu-west-2a", "eu-west-2b"]
}

variable "public_subnet_cidrs" {
  description = "Public subnet CIDR ranges."
  type        = list(string)
  default     = ["10.30.0.0/24", "10.30.1.0/24"]
}

variable "private_app_subnet_cidrs" {
  description = "Private application subnet CIDR ranges."
  type        = list(string)
  default     = ["10.30.10.0/24", "10.30.11.0/24"]
}

variable "private_db_subnet_cidrs" {
  description = "Private database subnet CIDR ranges."
  type        = list(string)
  default     = ["10.30.20.0/24", "10.30.21.0/24"]
}

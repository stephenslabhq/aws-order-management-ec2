variable "project_name" {
  description = "Name of the project."
  type        = string
}

variable "environment" {
  description = "Deployment environment, such as dev or prod."
  type        = string
}

variable "vpc_cidr" {
  description = "CIDR block for the VPC."
  type        = string
}

variable "availability_zones" {
  description = "Availability Zones used by the network."
  type        = list(string)

  validation {
    condition = (
      length(var.availability_zones) == 2 &&
      length(distinct(var.availability_zones)) == 2
    )
    error_message = "Provide exactly two distinct Availability Zones."
  }
}

variable "public_subnet_cidrs" {
  description = "CIDR blocks for public subnets, one per Availability Zone."
  type        = list(string)

  validation {
    condition = alltrue([
      for cidr in var.public_subnet_cidrs : can(cidrnetmask(cidr))
    ])
    error_message = "All public subnet CIDRs must be valid IPv4 CIDR ranges."
  }
}

variable "private_app_subnet_cidrs" {
  description = "CIDR blocks for private application subnets."
  type        = list(string)

  validation {
    condition = alltrue([
      for cidr in var.private_app_subnet_cidrs : can(cidrnetmask(cidr))
    ])
    error_message = "All private application subnet CIDRs must be valid IPv4 CIDR ranges."
  }
}

variable "private_db_subnet_cidrs" {
  description = "CIDR blocks for private database subnets."
  type        = list(string)

  validation {
    condition = alltrue([
      for cidr in var.private_db_subnet_cidrs : can(cidrnetmask(cidr))
    ])
    error_message = "All private database subnet CIDRs must be valid IPv4 CIDR ranges."
  }
}

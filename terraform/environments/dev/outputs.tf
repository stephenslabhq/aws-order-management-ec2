output "vpc_id" {
  description = "ID of the Dev VPC."
  value       = module.networking.vpc_id
}

output "public_subnet_ids" {
  description = "IDs of the Dev public subnets."
  value       = module.networking.public_subnet_ids
}

output "private_app_subnet_ids" {
  description = "IDs of the Dev private application subnets."
  value       = module.networking.private_app_subnet_ids
}

output "private_db_subnet_ids" {
  description = "IDs of the Dev private database subnets."
  value       = module.networking.private_db_subnet_ids
}

output "nat_gateway_ids" {
  description = "IDs of the Dev NAT Gateways."
  value       = module.networking.nat_gateway_ids
}

output "alb_security_group_id" {
  description = "Security group ID for the public Application Load Balancer."
  value       = module.security.alb_security_group_id
}

output "app_security_group_id" {
  description = "Security group ID for the private application instances."
  value       = module.security.app_security_group_id
}

output "database_security_group_id" {
  description = "Security group ID for the private database."
  value       = module.security.database_security_group_id
}

output "ecr_repository_name" {
  description = "Name of the Dev ECR repository."
  value       = module.ecr.repository_name
}

output "ecr_repository_url" {
  description = "URL of the Dev ECR repository."
  value       = module.ecr.repository_url
}

output "ecr_repository_arn" {
  description = "ARN of the Dev ECR repository."
  value       = module.ecr.repository_arn
}

output "application_secret_arn" {
  description = "ARN of the Dev application secret."
  value       = module.secrets.application_secret_arn
}

output "application_secret_name" {
  description = "Name of the Dev application secret."
  value       = module.secrets.application_secret_name
}

output "ec2_role_arn" {
  description = "ARN of the Dev EC2 IAM role."
  value       = module.iam.ec2_role_arn
}

output "ec2_role_name" {
  description = "Name of the Dev EC2 IAM role."
  value       = module.iam.ec2_role_name
}

output "instance_profile_name" {
  description = "Name of the Dev EC2 instance profile."
  value       = module.iam.instance_profile_name
}

output "instance_profile_arn" {
  description = "ARN of the Dev EC2 instance profile."
  value       = module.iam.instance_profile_arn
}

output "db_instance_identifier" {
  description = "Dev RDS database identifier."
  value       = module.rds.db_instance_identifier
}

output "db_endpoint" {
  description = "Dev RDS database endpoint."
  value       = module.rds.db_endpoint
}

output "db_name" {
  description = "Dev PostgreSQL database name."
  value       = module.rds.database_name
}

output "master_user_secret_arn" {
  description = "Secrets Manager ARN for the RDS-managed master credentials."
  value       = module.rds.master_user_secret_arn
}

output "alb_dns_name" {
  description = "Public DNS name of the Dev Application Load Balancer."
  value       = module.alb.alb_dns_name
}

output "alb_arn" {
  description = "Dev Application Load Balancer ARN."
  value       = module.alb.alb_arn
}

output "target_group_arn" {
  description = "Dev application target group ARN."
  value       = module.alb.target_group_arn
}

output "launch_template_id" {
  description = "Dev EC2 Launch Template ID."
  value       = module.ec2.launch_template_id
}

output "autoscaling_group_name" {
  description = "Dev Auto Scaling Group name."
  value       = module.ec2.autoscaling_group_name
}
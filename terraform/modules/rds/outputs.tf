output "db_instance_identifier" {
  description = "RDS database instance identifier."
  value       = aws_db_instance.this.identifier
}

output "db_endpoint" {
  description = "RDS database endpoint."
  value       = aws_db_instance.this.endpoint
}

output "db_address" {
  description = "RDS database hostname."
  value       = aws_db_instance.this.address
}

output "db_port" {
  description = "RDS database port."
  value       = aws_db_instance.this.port
}

output "database_name" {
  description = "Initial database name."
  value       = aws_db_instance.this.db_name
}

output "master_user_secret_arn" {
  description = "Secrets Manager ARN containing the RDS-managed master credentials."
  value       = aws_db_instance.this.master_user_secret[0].secret_arn
}
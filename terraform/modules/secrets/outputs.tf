output "application_secret_arn" {
  description = "ARN of the application Secrets Manager secret."
  value       = aws_secretsmanager_secret.application.arn
}

output "application_secret_name" {
  description = "Name of the application Secrets Manager secret."
  value       = aws_secretsmanager_secret.application.name
}
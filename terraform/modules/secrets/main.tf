locals {
  secret_name = "${var.project_name}/${var.environment}/application"

  common_tags = {
    Project     = var.project_name
    Environment = var.environment
    ManagedBy   = "Terraform"
  }
}

resource "aws_secretsmanager_secret" "application" {
  name                    = local.secret_name
  description             = "Runtime configuration for the ${var.environment} Order Management application."
  recovery_window_in_days = 7

  tags = merge(local.common_tags, {
    Name = local.secret_name
  })
}
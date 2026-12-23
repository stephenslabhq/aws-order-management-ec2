output "vpc_id" {
  description = "ID of the VPC."
  value       = aws_vpc.this.id
}

output "public_subnet_ids" {
  description = "IDs of the public subnets."
  value       = [for az in var.availability_zones : aws_subnet.public[az].id]
}

output "private_app_subnet_ids" {
  description = "IDs of the private application subnets."
  value       = [for az in var.availability_zones : aws_subnet.private_app[az].id]
}

output "private_db_subnet_ids" {
  description = "IDs of the private database subnets."
  value       = [for az in var.availability_zones : aws_subnet.private_db[az].id]
}

output "nat_gateway_ids" {
  description = "IDs of the NAT Gateways."
  value       = { for az, gateway in aws_nat_gateway.this : az => gateway.id }
}

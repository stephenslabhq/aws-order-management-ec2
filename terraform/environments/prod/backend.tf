terraform {
  backend "s3" {
    bucket       = "aws-order-management-ec2-tfstate-081210442423-eu-west-2"
    key          = "aws-order-management/prod/terraform.tfstate"
    region       = "eu-west-2"
    encrypt      = true
    use_lockfile = true
  }
}

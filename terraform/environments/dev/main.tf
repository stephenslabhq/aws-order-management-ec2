module "networking" {
  source = "../../modules/networking"

  project_name             = var.project_name
  environment              = var.environment
  vpc_cidr                 = var.vpc_cidr
  availability_zones       = var.availability_zones
  public_subnet_cidrs      = var.public_subnet_cidrs
  private_app_subnet_cidrs = var.private_app_subnet_cidrs
  private_db_subnet_cidrs  = var.private_db_subnet_cidrs
}

module "security" {
  source = "../../modules/security"

  project_name = var.project_name
  environment  = var.environment
  vpc_id       = module.networking.vpc_id
}

module "ecr" {
  source = "../../modules/ecr"

  project_name = var.project_name
  environment  = var.environment
}

module "secrets" {
  source = "../../modules/secrets"

  project_name = var.project_name
  environment  = var.environment
}

module "iam" {
  source = "../../modules/iam"

  project_name                   = var.project_name
  environment                    = var.environment
  ecr_repository_arn             = module.ecr.repository_arn
  application_secret_arn         = module.secrets.application_secret_arn
  deployment_artifact_bucket_arn = module.cicd.artifact_bucket_arn
}

module "rds" {
  source = "../../modules/rds"

  project_name      = var.project_name
  environment       = var.environment
  subnet_ids        = module.networking.private_db_subnet_ids
  security_group_id = module.security.database_security_group_id

  database_name   = "cham_orders"
  master_username = "dbadmin"

  engine_version = "16.16"
  instance_class = "db.t4g.micro"

  allocated_storage     = 20
  max_allocated_storage = 100

  multi_az                = false
  backup_retention_period = 7
  deletion_protection     = false
  skip_final_snapshot     = true
}

module "alb" {
  source = "../../modules/alb"

  project_name      = var.project_name
  environment       = var.environment
  vpc_id            = module.networking.vpc_id
  public_subnet_ids = module.networking.public_subnet_ids
  security_group_id = module.security.alb_security_group_id
}

module "ec2" {
  source = "../../modules/ec2"

  project_name = var.project_name
  environment  = var.environment
  aws_region   = var.aws_region

  instance_type = "t3.medium"

  subnet_ids            = module.networking.private_app_subnet_ids
  security_group_id     = module.security.app_security_group_id
  instance_profile_name = module.iam.instance_profile_name
  target_group_arn      = module.alb.target_group_arn

  min_size         = 2
  desired_capacity = 2
  max_size         = 4

  health_check_grace_period = 600
  root_volume_size          = 20
}

module "cicd" {
  source = "../../modules/cicd"

  project_name = var.project_name
  environment  = var.environment

  vpc_id = module.networking.vpc_id

  # Keep Jenkins in the first private application subnet.
  subnet_id = module.networking.private_app_subnet_ids[0]

  ecr_repository_arn = module.ecr.repository_arn

  autoscaling_group_name = module.ec2.autoscaling_group_name
  target_group_name      = split("/", module.alb.target_group_arn)[1]
}
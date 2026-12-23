locals {
  name = "${var.project_name}-${var.environment}"

  common_tags = {
    Project     = var.project_name
    Environment = var.environment
    ManagedBy   = "Terraform"
  }
}

# Retrieve the latest official Amazon Linux 2023 AMI.
data "aws_ssm_parameter" "al2023_ami" {
  name = "/aws/service/ami-amazon-linux-latest/al2023-ami-kernel-default-x86_64"
}

# EC2 Launch Template
resource "aws_launch_template" "this" {
  name_prefix   = "${local.name}-"
  description   = "Launch template for the ${var.environment} Order Management application."
  image_id      = data.aws_ssm_parameter.al2023_ami.value
  instance_type = var.instance_type

  update_default_version = true

  iam_instance_profile {
    name = var.instance_profile_name
  }

  network_interfaces {
    associate_public_ip_address = false
    security_groups             = [var.security_group_id]
    delete_on_termination       = true
  }

  metadata_options {
    http_endpoint               = "enabled"
    http_tokens                 = "required"
    http_put_response_hop_limit = 1
  }

  block_device_mappings {
    device_name = "/dev/xvda"

    ebs {
      volume_size           = var.root_volume_size
      volume_type           = "gp3"
      encrypted             = true
      delete_on_termination = true
    }
  }

  # Install Docker, SSM prerequisites and CodeDeploy agent.
  user_data = base64encode(<<-USER_DATA
    #!/bin/bash
    set -euxo pipefail

    exec > >(tee /var/log/user-data.log | logger -t user-data -s 2>/dev/console) 2>&1

    dnf install -y docker wget

    systemctl enable --now docker

    # Install the AWS CodeDeploy agent v2.
    wget "https://aws-codedeploy-${var.aws_region}.s3.${var.aws_region}.amazonaws.com/latestv2/install" \
      -O /tmp/codedeploy-install

    chmod +x /tmp/codedeploy-install
    /tmp/codedeploy-install auto

    systemctl enable --now codedeploy-agent

    # Ensure Systems Manager Agent is running.
    systemctl enable --now amazon-ssm-agent
  USER_DATA
  )

  tag_specifications {
    resource_type = "instance"

    tags = merge(local.common_tags, {
      Name = "${local.name}-app"
    })
  }

  tag_specifications {
    resource_type = "volume"

    tags = merge(local.common_tags, {
      Name = "${local.name}-app-volume"
    })
  }

  tags = merge(local.common_tags, {
    Name = "${local.name}-launch-template"
  })

  lifecycle {
    create_before_destroy = true
  }
}

# Auto Scaling Group
resource "aws_autoscaling_group" "this" {
  name = "${local.name}-asg"

  min_size         = var.min_size
  desired_capacity = var.desired_capacity
  max_size         = var.max_size

  vpc_zone_identifier = var.subnet_ids

  target_group_arns = [
    var.target_group_arn
  ]

  health_check_type         = "EC2"
  health_check_grace_period = var.health_check_grace_period

  launch_template {
    id      = aws_launch_template.this.id
    version = aws_launch_template.this.latest_version
  }

  # Spread instances across the configured Availability Zones.
  availability_zone_distribution {
    capacity_distribution_strategy = "balanced-best-effort"
  }

  dynamic "tag" {
    for_each = local.common_tags

    content {
      key                 = tag.key
      value               = tag.value
      propagate_at_launch = true
    }
  }

  tag {
    key                 = "Name"
    value               = "${local.name}-app"
    propagate_at_launch = true
  }

  lifecycle {
    create_before_destroy = true
    ignore_changes        = [desired_capacity]
  }
}
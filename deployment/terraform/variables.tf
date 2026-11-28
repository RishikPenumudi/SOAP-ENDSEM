variable "aws_region" {
  description = "AWS region for deploying the Smart Parking EC2 host."
  type        = string
  default     = "ap-south-1"
}

variable "project_name" {
  description = "Name prefix for all created AWS resources."
  type        = string
  default     = "smart-parking"
}

variable "instance_type" {
  description = "EC2 instance type. t3.medium (2 vCPU, 4 GB RAM) is recommended for all 7 containers and Docker builds."
  type        = string
  default     = "t3.medium"
}

variable "ebs_volume_size" {
  description = "Root EBS gp3 volume size in GB (for Docker images, Maven cache, and persistent PostgreSQL volume)."
  type        = number
  default     = 30
}

variable "swap_size_gb" {
  description = "Swap file size in GB created during instance initialization as build/burst headroom."
  type        = number
  default     = 2
}

variable "allowed_ssh_cidr" {
  description = "Optional CIDR allowed for SSH (port 22), e.g. YOUR_IP/32. Leave empty to disable SSH and use AWS SSM Session Manager."
  type        = string
  default     = ""
}

variable "key_name" {
  description = "Optional EC2 Key Pair name if SSH access is enabled."
  type        = string
  default     = null
}

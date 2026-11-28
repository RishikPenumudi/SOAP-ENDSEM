output "instance_id" {
  description = "EC2 instance ID"
  value       = aws_instance.parking_host.id
}

output "public_ip" {
  description = "Public IPv4 address of the EC2 host"
  value       = aws_instance.parking_host.public_ip
}

output "application_url" {
  description = "Public HTTP URL served by Nginx (proxies /api/* to API Gateway)"
  value       = "http://${aws_instance.parking_host.public_ip}"
}

output "ssm_session_command" {
  description = "AWS Systems Manager Session Manager command (no SSH key required)"
  value       = "aws ssm start-session --target ${aws_instance.parking_host.id} --region ${var.aws_region}"
}

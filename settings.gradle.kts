rootProject.name = "ai-trust-platform"

include(
    "libs:common-kernel",
    "apps:backend:auth-service",
    "apps:backend:api-gateway",
    "apps:backend:user-service",
    "apps:backend:ai-service",
    "apps:backend:verification-service"
)

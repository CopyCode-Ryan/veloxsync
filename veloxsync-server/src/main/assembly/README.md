# VeloxSync Community Edition v0.5.0

High-performance data synchronization engine powered by Java 21 Virtual Threads.

## Quick Start

```bash
# 1. Extract the archive
tar -xzf veloxsync-0.5.0.tar.gz
cd veloxsync-0.5.0

# 2. Start the server
./bin/start.sh

# 3. Access the UI
open http://localhost:8080
```

## Requirements

- Java 21 or higher
- 256MB minimum RAM (1GB recommended)

## Directory Structure

```
veloxsync-0.5.0/
├── bin/              # Start/stop scripts
├── config/           # External configuration (optional)
├── lib/              # Application JAR
├── logs/             # Log files (auto-created)
├── data/             # H2 database files (auto-created)
├── LICENSE           # Apache License 2.0
├── NOTICE            # Third-party attributions
└── README.md         # This file
```

## Configuration

Copy `config/application.yml.example` to `config/application.yml` to customize settings.

Key configurations:
- `server.port`: HTTP port (default: 8080)
- `spring.datasource.url`: Database path
- `veloxsync.pipeline.default-parallelism`: Default parallelism (default: 10)

## Docker

```bash
docker run -d \
  -p 8080:8080 \
  -v veloxsync-data:/app/data \
  -v veloxsync-logs:/app/logs \
  veloxsync/community:0.5.0
```

## Documentation

- API Docs: http://localhost:8080/swagger-ui.html (coming soon)
- H2 Console: http://localhost:8080/h2-console

## License

Apache License 2.0 - see LICENSE file

## Support

- GitHub Issues: https://github.com/coffers-tech/veloxsync
- Email: support@coffers.tech

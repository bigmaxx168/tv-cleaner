FROM ubuntu:24.04
ENV DEBIAN_FRONTEND=noninteractive
RUN apt-get update \
 && apt-get install -y --no-install-recommends \
      python3 python3-venv ca-certificates git libmagic1 \
      openjdk-17-jdk-headless apksigner \
 && rm -rf /var/lib/apt/lists/*

# Ubuntu 24.04 ships fdroidserver 2.2.1, whose androguard cannot read the resource
# table of an AGP 8 APK ("res1 must be zero"). The PyPI release tracks androguard 4.
RUN python3 -m venv /opt/fdroid \
 && /opt/fdroid/bin/pip install --no-cache-dir --upgrade pip \
 && /opt/fdroid/bin/pip install --no-cache-dir "fdroidserver>=2.4"
ENV PATH=/opt/fdroid/bin:$PATH
WORKDIR /work

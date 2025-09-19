#!/bin/bash

echo "🔧 Installing dependencies for Let's Play API..."
echo "=============================================="

# Colors
GREEN='\033[0;32m'
RED='\033[0;31m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
NC='\033[0m'

# Detect OS distribution
if [[ "$OSTYPE" == "darwin"* ]]; then
    OS="macOS"
    VER=$(sw_vers -productVersion)
elif [ -f /etc/os-release ]; then
    . /etc/os-release
    OS=$NAME
    VER=$VERSION_ID
elif type lsb_release >/dev/null 2>&1; then
    OS=$(lsb_release -si)
    VER=$(lsb_release -sr)
else
    OS=$(uname -s)
    VER=$(uname -r)
fi

echo -e "${BLUE}Detected OS: $OS $VER${NC}"

# Function to install packages based on OS
install_packages() {
    local packages="$1"
    case $OS in
        *"macOS"*)
            echo -e "${BLUE}Installing packages using Homebrew...${NC}"
            if ! command -v brew &> /dev/null; then
                echo -e "${RED}Homebrew not found! Please install Homebrew first:${NC}"
                echo '/bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"'
                exit 1
            fi
            brew install $packages
            ;;
        *"Ubuntu"*|*"Debian"*)
            echo -e "${BLUE}Installing packages using apt...${NC}"
            sudo apt update
            sudo apt install -y $packages
            ;;
        *"CentOS"*|*"Red Hat"*|*"Rocky"*|*"AlmaLinux"*)
            echo -e "${BLUE}Installing packages using yum...${NC}"
            sudo yum update -y
            sudo yum install -y $packages
            ;;
        *"Fedora"*)
            echo -e "${BLUE}Installing packages using dnf...${NC}"
            sudo dnf update -y
            sudo dnf install -y $packages
            ;;
        *)
            echo -e "${RED}Unsupported OS: $OS${NC}"
            echo "Please install the following packages manually:"
            echo "- Java 17 or higher"
            echo "- Maven"
            echo "- MongoDB or Docker"
            exit 1
            ;;
    esac
}

# Check and install Java
echo -e "${BLUE}Checking Java...${NC}"
if ! command -v java &> /dev/null; then
    echo -e "${YELLOW}Java not found. Installing OpenJDK 17...${NC}"
    case $OS in
        *"macOS"*)
            install_packages "openjdk@17"
            ;;
        *"Ubuntu"*|*"Debian"*)
            install_packages "openjdk-17-jdk"
            ;;
        *"CentOS"*|*"Red Hat"*|*"Rocky"*|*"AlmaLinux"*|*"Fedora"*)
            install_packages "java-17-openjdk-devel"
            ;;
    esac
else
    JAVA_VERSION=$(java -version 2>&1 | head -n 1 | cut -d'"' -f2 | cut -d'.' -f1)
    if [ "$JAVA_VERSION" -lt 17 ]; then
        echo -e "${YELLOW}Java $JAVA_VERSION found, but Java 17+ is required. Installing OpenJDK 17...${NC}"
        case $OS in
            *"macOS"*)
                install_packages "openjdk@17"
                ;;
            *"Ubuntu"*|*"Debian"*)
                install_packages "openjdk-17-jdk"
                ;;
            *"CentOS"*|*"Red Hat"*|*"Rocky"*|*"AlmaLinux"*|*"Fedora"*)
                install_packages "java-17-openjdk-devel"
                ;;
        esac
    else
        echo -e "${GREEN}Java $JAVA_VERSION found${NC}"
    fi
fi

# Check and install Maven
echo -e "${BLUE}Checking Maven...${NC}"
if ! command -v mvn &> /dev/null; then
    echo -e "${YELLOW}Maven not found. Installing Maven...${NC}"
    case $OS in
        *"macOS"*)
            install_packages "maven"
            ;;
        *"Ubuntu"*|*"Debian"*)
            install_packages "maven"
            ;;
        *"CentOS"*|*"Red Hat"*|*"Rocky"*|*"AlmaLinux"*|*"Fedora"*)
            install_packages "maven"
            ;;
    esac
else
    echo -e "${GREEN}Maven found${NC}"
fi

# Check and install Docker (for MongoDB)
echo -e "${BLUE}Checking Docker...${NC}"
if ! command -v docker &> /dev/null; then
    echo -e "${YELLOW}Docker not found. Installing Docker...${NC}"
    case $OS in
        *"macOS"*)
            install_packages "--cask docker"
            echo -e "${YELLOW}  Please start Docker Desktop from Applications folder${NC}"
            ;;
        *"Ubuntu"*|*"Debian"*)
            # Install Docker
            curl -fsSL https://get.docker.com -o get-docker.sh
            sudo sh get-docker.sh
            sudo usermod -aG docker $USER
            rm get-docker.sh
            ;;
        *"CentOS"*|*"Red Hat"*|*"Rocky"*|*"AlmaLinux"*|*"Fedora"*)
            install_packages "docker"
            sudo systemctl start docker
            sudo systemctl enable docker
            sudo usermod -aG docker $USER
            ;;
    esac
    if [[ "$OS" != *"macOS"* ]]; then
        echo -e "${YELLOW}  Please log out and log back in for Docker group changes to take effect${NC}"
    fi
else
    echo -e "${GREEN} Docker found${NC}"
fi

# Check if user is in docker group
if command -v docker &> /dev/null; then
    if ! groups $USER | grep -q docker; then
        echo -e "${YELLOW}  Adding user to docker group...${NC}"
        sudo usermod -aG docker $USER
        echo -e "${YELLOW}  Please log out and log back in for Docker group changes to take effect${NC}"
    fi
fi

echo -e "\n${GREEN}🎉 Dependency installation complete!${NC}"
echo -e "${BLUE}Next steps:${NC}"
if [[ "$OS" == *"macOS"* ]]; then
    echo "1. If Docker was installed, start Docker Desktop from Applications folder"
    echo "2. Run: ./Run/start-macos.sh"
    echo "3. Or follow the manual setup in SETUP-LINUX.md"
else
    echo "1. If Docker was installed, log out and log back in"
    echo "2. Run: ./Run/start-linux.sh"
    echo "3. Or follow the manual setup in SETUP-LINUX.md"
fi

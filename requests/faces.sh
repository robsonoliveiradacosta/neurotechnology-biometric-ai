#!/usr/bin/env bash
# Requisições HTTPie para FaceResource (/v1/faces)
# Uso: ./requests/faces.sh <comando> [arquivo_imagem]
# Exemplos:
#   ./requests/faces.sh enroll foto.jpg

BASE_URL="${BASE_URL:-http://localhost:8080}"

enroll() {
    [[ $# -eq 0 ]] && { echo "Informe ao menos uma imagem: ./requests/faces.sh enroll <arquivo1> [arquivo2 ...]"; exit 1; }
    local args=()
    for image in "$@"; do
        args+=("images@$image")
    done
    http --form POST "$BASE_URL/v1/faces/enroll" "${args[@]}"
}

identify() {
    local image="${1:?Informe o caminho da imagem: ./requests/faces.sh identify <arquivo>}"
    http --form POST "$BASE_URL/v1/faces/identify" \
        image@"$image"
}

case "${1:-}" in
    enroll) shift; enroll "$@" ;;
    identify) identify "$2" ;;
    *)
        echo "Comandos disponíveis:"
        echo "  enroll <arquivo1> [arquivo2 ...]  Enrolls a face image (multipart/form-data)"
        echo "  identify <arquivo>               Identifies a face from enrolled subjects (multipart/form-data)"
        ;;
esac

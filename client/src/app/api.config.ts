/**
 * URL de base de l'API : chemin RELATIF, donc même origine que la page.
 * - en dev (npm start) : proxy.conf.json transmet /api vers http://localhost:8087 ;
 * - dans Docker : Nginx (client/nginx.conf) transmet /api vers le service "api".
 * Le back est servi sous /api grâce à server.servlet.context-path.
 */
export const API_BASE_URL = '/api';

package hu.malaclord.shire.client.web.model;

public record ApiResponse<T>(boolean success, int results, T data) {
}

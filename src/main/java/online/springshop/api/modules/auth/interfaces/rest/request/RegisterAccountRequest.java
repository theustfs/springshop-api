package online.springshop.api.modules.auth.interfaces.rest.request;

public record RegisterAccountRequest (
    String email,
    String password
)
{

}
